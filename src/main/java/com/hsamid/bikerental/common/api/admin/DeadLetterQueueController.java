package com.hsamid.bikerental.common.api.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.messaging.EventBus;
import com.hsamid.bikerental.common.messaging.dlq.DLQStatus;
import com.hsamid.bikerental.common.messaging.dlq.FailedProjection;
import com.hsamid.bikerental.common.messaging.dlq.FailedProjectionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Admin API for managing failed projections in the Dead Letter Queue.
 * Provides endpoints for viewing, retrying, and resolving failed events.
 */
@RestController
@RequestMapping("/api/admin/dlq")
public class DeadLetterQueueController {

    private static final Logger log = LoggerFactory.getLogger(DeadLetterQueueController.class);

    private final FailedProjectionRepository dlqRepository;
    private final EventBus eventBus;
    private final ObjectMapper objectMapper;

    public DeadLetterQueueController(FailedProjectionRepository dlqRepository,
                                    EventBus eventBus,
                                    ObjectMapper objectMapper) {
        this.dlqRepository = dlqRepository;
        this.eventBus = eventBus;
        this.objectMapper = objectMapper;
    }

    /**
     * List all failed projections with pagination and sorting.
     * Default sort by globalSequence ascending.
     */
    @GetMapping
    public ResponseEntity<Page<FailedProjection>> listFailedProjections(
            @PageableDefault(size = 20, sort = "globalSequence", direction = Sort.Direction.ASC)
            Pageable pageable,
            @RequestParam(required = false) DLQStatus status) {

        Page<FailedProjection> failures = status != null
                ? dlqRepository.findByStatus(status, pageable)
                : dlqRepository.findAll(pageable);

        return ResponseEntity.ok(failures);
    }

    /**
     * Get details of a specific failed projection by ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<FailedProjection> getFailureDetails(@PathVariable String id) {
        return dlqRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Get failed projections within a global sequence range.
     */
    @GetMapping("/range")
    public ResponseEntity<List<FailedProjection>> getFailuresBySequenceRange(
            @RequestParam Long from,
            @RequestParam Long to) {

        List<FailedProjection> failures = dlqRepository.findByGlobalSequenceBetween(from, to);
        return ResponseEntity.ok(failures);
    }

    /**
     * Retry a specific failed projection by ID.
     * Deserializes the event and republishes it to the event bus.
     */
    @PostMapping("/{id}/retry")
    public ResponseEntity<RetryResponse> retryFailedProjection(@PathVariable String id) {
        return dlqRepository.findById(id)
                .map(failure -> {
                    try {
                        // Mark as retrying
                        failure.markAsRetrying();
                        failure.incrementRetryCount();
                        dlqRepository.save(failure);

                        // Deserialize and republish event
                        DomainEvent event = deserializeEvent(failure);
                        eventBus.publish(event);

                        log.info("Manually retried failed projection: {}", id);

                        return ResponseEntity.ok(new RetryResponse(id, "Event republished successfully"));

                    } catch (Exception e) {
                        log.error("Failed to retry projection: {}", id, e);
                        return ResponseEntity.internalServerError()
                                .body(new RetryResponse(id, "Retry failed: " + e.getMessage()));
                    }
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Mark a failed projection as resolved (manually ignore).
     */
    @PostMapping("/{id}/resolve")
    public ResponseEntity<Void> resolveFailedProjection(@PathVariable String id) {
        return dlqRepository.findById(id)
                .map(failure -> {
                    failure.markAsResolved();
                    dlqRepository.save(failure);
                    log.info("Marked failed projection as resolved: {}", id);
                    return ResponseEntity.ok().<Void>build();
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Retry all pending failed projections in globalSequence order.
     */
    @PostMapping("/retry-all")
    public ResponseEntity<BatchRetryResponse> retryAllPending() {
        List<FailedProjection> pendingFailures = dlqRepository.findByStatus(DLQStatus.PENDING);

        // Sort by global sequence for ordered replay
        pendingFailures.sort((a, b) -> {
            if (a.getGlobalSequence() == null) return 1;
            if (b.getGlobalSequence() == null) return -1;
            return a.getGlobalSequence().compareTo(b.getGlobalSequence());
        });

        int successCount = 0;
        int failureCount = 0;

        for (FailedProjection failure : pendingFailures) {
            try {
                failure.markAsRetrying();
                failure.incrementRetryCount();
                dlqRepository.save(failure);

                DomainEvent event = deserializeEvent(failure);
                eventBus.publish(event);

                successCount++;
            } catch (Exception e) {
                log.error("Failed to retry projection {} during batch retry", failure.getId(), e);
                failureCount++;
            }
        }

        log.info("Batch retry completed: {} succeeded, {} failed", successCount, failureCount);

        return ResponseEntity.ok(new BatchRetryResponse(
                pendingFailures.size(),
                successCount,
                failureCount
        ));
    }

    /**
     * Retry failed projections within a specific global sequence range.
     */
    @PostMapping("/retry-range")
    public ResponseEntity<BatchRetryResponse> retryBySequenceRange(
            @RequestParam Long from,
            @RequestParam Long to) {

        List<FailedProjection> failures = dlqRepository.findByGlobalSequenceBetween(from, to);

        // Filter only pending/retrying
        failures = failures.stream()
                .filter(f -> f.getStatus() == DLQStatus.PENDING || f.getStatus() == DLQStatus.RETRYING)
                .sorted((a, b) -> a.getGlobalSequence().compareTo(b.getGlobalSequence()))
                .toList();

        int successCount = 0;
        int failureCount = 0;

        for (FailedProjection failure : failures) {
            try {
                failure.markAsRetrying();
                failure.incrementRetryCount();
                dlqRepository.save(failure);

                DomainEvent event = deserializeEvent(failure);
                eventBus.publish(event);

                successCount++;
            } catch (Exception e) {
                log.error("Failed to retry projection {} during range retry", failure.getId(), e);
                failureCount++;
            }
        }

        log.info("Range retry ({}-{}) completed: {} succeeded, {} failed", from, to, successCount, failureCount);

        return ResponseEntity.ok(new BatchRetryResponse(
                failures.size(),
                successCount,
                failureCount
        ));
    }

    /**
     * Abandon a failed projection (delete from DLQ).
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> abandonFailedProjection(@PathVariable String id) {
        return dlqRepository.findById(id)
                .map(failure -> {
                    failure.markAsAbandoned();
                    dlqRepository.save(failure);
                    log.info("Marked failed projection as abandoned: {}", id);
                    return ResponseEntity.ok().<Void>build();
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Deserialize event from JSON stored in FailedProjection.
     */
    private DomainEvent deserializeEvent(FailedProjection failure) throws Exception {
        Class<?> eventClass = Class.forName(failure.getEventType());
        return (DomainEvent) objectMapper.readValue(failure.getEventData(), eventClass);
    }

    // Response DTOs

    public record RetryResponse(String id, String message) {}

    public record BatchRetryResponse(int total, int succeeded, int failed) {}
}
