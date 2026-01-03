package com.hsamid.bikerental.bike.query.api.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hsamid.bikerental.bike.query.dlq.BikeFailedProjection;
import com.hsamid.bikerental.bike.query.dlq.BikeFailedProjectionRepository;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.messaging.EventBus;
import com.hsamid.bikerental.common.messaging.dlq.DLQStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Admin API for managing bike projection failures in the Dead Letter Queue.
 * Provides endpoints for viewing, retrying, and resolving failed bike events.
 */
@RestController
@RequestMapping("/api/admin/bike/dlq")
public class BikeDLQController {

    private static final Logger log = LoggerFactory.getLogger(BikeDLQController.class);

    private final BikeFailedProjectionRepository dlqRepository;
    private final MongoTemplate mongoTemplate;
    private final EventBus bikeEventBus;
    private final ObjectMapper objectMapper;
    private final com.hsamid.bikerental.common.domain.EventTypeRegistry eventTypeRegistry;

    public BikeDLQController(BikeFailedProjectionRepository dlqRepository,
                            MongoTemplate mongoTemplate,
                            @Qualifier("bikeEventBus") EventBus bikeEventBus,
                            ObjectMapper objectMapper,
                            com.hsamid.bikerental.common.domain.EventTypeRegistry eventTypeRegistry) {
        this.dlqRepository = dlqRepository;
        this.mongoTemplate = mongoTemplate;
        this.bikeEventBus = bikeEventBus;
        this.objectMapper = objectMapper;
        this.eventTypeRegistry = eventTypeRegistry;
    }

    /**
     * List all failed bike projections with pagination and sorting.
     * Default sort by globalSequence ascending.
     */
    @GetMapping
    public ResponseEntity<Page<BikeFailedProjection>> listFailedProjections(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "globalSequence") String sortBy,
            @RequestParam(defaultValue = "ASC") Sort.Direction direction,
            @RequestParam(required = false) DLQStatus status) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));

        Page<BikeFailedProjection> failures;
        if (status != null) {
            Query query = new Query(Criteria.where("status").is(status)).with(pageable);
            List<BikeFailedProjection> results = mongoTemplate.find(query, BikeFailedProjection.class);
            long count = mongoTemplate.count(Query.query(Criteria.where("status").is(status)), BikeFailedProjection.class);
            failures = PageableExecutionUtils.getPage(results, pageable, () -> count);
        } else {
            Query query = new Query().with(pageable);
            List<BikeFailedProjection> results = mongoTemplate.find(query, BikeFailedProjection.class);
            long count = mongoTemplate.count(new Query(), BikeFailedProjection.class);
            failures = PageableExecutionUtils.getPage(results, pageable, () -> count);
        }

        return ResponseEntity.ok(failures);
    }

    /**
     * Get details of a specific failed bike projection by ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<BikeFailedProjection> getFailureDetails(@PathVariable String id) {
        return dlqRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Get failed bike projections within a global sequence range.
     */
    @GetMapping("/range")
    public ResponseEntity<List<BikeFailedProjection>> getFailuresBySequenceRange(
            @RequestParam Long from,
            @RequestParam Long to) {

        Query query = new Query(Criteria.where("globalSequence").gte(from).lte(to))
                .with(Sort.by(Sort.Direction.ASC, "globalSequence"));
        List<BikeFailedProjection> failures = mongoTemplate.find(query, BikeFailedProjection.class);
        return ResponseEntity.ok(failures);
    }

    /**
     * Retry a specific failed bike projection by ID.
     * Deserializes the event and republishes it to the bike event bus.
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
                        bikeEventBus.publish(event);

                        log.info("Manually retried bike failed projection: {}", id);

                        return ResponseEntity.ok(new RetryResponse(id, "Event republished successfully"));

                    } catch (Exception e) {
                        log.error("Failed to retry bike projection: {}", id, e);
                        return ResponseEntity.internalServerError()
                                .body(new RetryResponse(id, "Retry failed: " + e.getMessage()));
                    }
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Mark a failed bike projection as resolved (manually ignore).
     */
    @PostMapping("/{id}/resolve")
    public ResponseEntity<Void> resolveFailedProjection(@PathVariable String id) {
        return dlqRepository.findById(id)
                .map(failure -> {
                    failure.markAsResolved();
                    dlqRepository.save(failure);
                    log.info("Marked bike failed projection as resolved: {}", id);
                    return ResponseEntity.ok().<Void>build();
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Retry all pending failed bike projections in globalSequence order.
     */
    @PostMapping("/retry-all")
    public ResponseEntity<BatchRetryResponse> retryAllPending() {
        Query query = new Query(Criteria.where("status").is(DLQStatus.PENDING))
                .with(Sort.by(Sort.Direction.ASC, "globalSequence"));
        List<BikeFailedProjection> pendingFailures = mongoTemplate.find(query, BikeFailedProjection.class);

        int successCount = 0;
        int failureCount = 0;

        for (BikeFailedProjection failure : pendingFailures) {
            try {
                failure.markAsRetrying();
                failure.incrementRetryCount();
                dlqRepository.save(failure);

                DomainEvent event = deserializeEvent(failure);
                bikeEventBus.publish(event);

                successCount++;
            } catch (Exception e) {
                log.error("Failed to retry bike projection {} during batch retry", failure.getId(), e);
                failureCount++;
            }
        }

        log.info("Bike batch retry completed: {} succeeded, {} failed", successCount, failureCount);

        return ResponseEntity.ok(new BatchRetryResponse(
                pendingFailures.size(),
                successCount,
                failureCount
        ));
    }

    /**
     * Retry failed bike projections within a specific global sequence range.
     */
    @PostMapping("/retry-range")
    public ResponseEntity<BatchRetryResponse> retryBySequenceRange(
            @RequestParam Long from,
            @RequestParam Long to) {

        Query query = new Query(
                Criteria.where("globalSequence").gte(from).lte(to)
                        .and("status").in(DLQStatus.PENDING, DLQStatus.RETRYING))
                .with(Sort.by(Sort.Direction.ASC, "globalSequence"));
        List<BikeFailedProjection> failures = mongoTemplate.find(query, BikeFailedProjection.class);

        int successCount = 0;
        int failureCount = 0;

        for (BikeFailedProjection failure : failures) {
            try {
                failure.markAsRetrying();
                failure.incrementRetryCount();
                dlqRepository.save(failure);

                DomainEvent event = deserializeEvent(failure);
                bikeEventBus.publish(event);

                successCount++;
            } catch (Exception e) {
                log.error("Failed to retry bike projection {} during range retry", failure.getId(), e);
                failureCount++;
            }
        }

        log.info("Bike range retry ({}-{}) completed: {} succeeded, {} failed", from, to, successCount, failureCount);

        return ResponseEntity.ok(new BatchRetryResponse(
                failures.size(),
                successCount,
                failureCount
        ));
    }

    /**
     * Abandon a failed bike projection (mark as abandoned).
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> abandonFailedProjection(@PathVariable String id) {
        return dlqRepository.findById(id)
                .map(failure -> {
                    failure.markAsAbandoned();
                    dlqRepository.save(failure);
                    log.info("Marked bike failed projection as abandoned: {}", id);
                    return ResponseEntity.ok().<Void>build();
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Deserialize event from JSON stored in BikeFailedProjection.
     */
    private DomainEvent deserializeEvent(BikeFailedProjection failure) throws Exception {
        Class<? extends DomainEvent> eventClass = eventTypeRegistry.getEventClass(failure.getEventType());
        return objectMapper.readValue(failure.getEventData(), eventClass);
    }

    // Response DTOs

    public record RetryResponse(String id, String message) {}

    public record BatchRetryResponse(int total, int succeeded, int failed) {}
}
