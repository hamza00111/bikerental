package com.hsamid.bikerental.common.monitoring;

import com.hsamid.bikerental.common.domain.EventStore;
import com.hsamid.bikerental.common.messaging.dlq.DLQStatus;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Health indicator for projection processing across all bounded contexts.
 * Aggregates DLQ metrics from all DLQHealthProvider implementations (bike, user, etc.).
 * Uses dependency inversion to avoid coupling common module to specific contexts.
 */
@Component("projectionHealth")
public class ProjectionHealthIndicator implements HealthIndicator {

    private final List<DLQHealthProvider> dlqHealthProviders;
    private final EventStore<String> eventStore;

    // Configurable thresholds
    private static final int MAX_DLQ_SIZE_WARNING = 50;
    private static final int MAX_DLQ_SIZE_CRITICAL = 100;
    private static final long MAX_FAILURE_AGE_MINUTES_WARNING = 30;
    private static final long MAX_FAILURE_AGE_MINUTES_CRITICAL = 60;
    private static final long MAX_SEQUENCE_LAG_WARNING = 1000;
    private static final long MAX_SEQUENCE_LAG_CRITICAL = 5000;

    public ProjectionHealthIndicator(List<DLQHealthProvider> dlqHealthProviders,
                                    EventStore<String> eventStore) {
        this.dlqHealthProviders = dlqHealthProviders;
        this.eventStore = eventStore;
    }

    @Override
    public Health health() {
        try {
            Map<String, Object> details = new HashMap<>();
            Map<String, Map<String, Long>> contextDetails = new HashMap<>();

            // Aggregate counts from all contexts
            long totalPending = 0;
            long totalRetrying = 0;
            long totalResolved = 0;
            long totalAbandoned = 0;

            for (DLQHealthProvider provider : dlqHealthProviders) {
                long pending = provider.countByStatus(DLQStatus.PENDING);
                long retrying = provider.countByStatus(DLQStatus.RETRYING);
                long resolved = provider.countByStatus(DLQStatus.RESOLVED);
                long abandoned = provider.countByStatus(DLQStatus.ABANDONED);

                totalPending += pending;
                totalRetrying += retrying;
                totalResolved += resolved;
                totalAbandoned += abandoned;

                // Per-context breakdown
                Map<String, Long> contextMetrics = new HashMap<>();
                contextMetrics.put("pending", pending);
                contextMetrics.put("retrying", retrying);
                contextMetrics.put("resolved", resolved);
                contextMetrics.put("abandoned", abandoned);
                contextDetails.put(provider.getContextName(), contextMetrics);
            }

            long totalDlqSize = totalPending + totalRetrying;

            details.put("total_dlq_size", totalDlqSize);
            details.put("total_pending", totalPending);
            details.put("total_retrying", totalRetrying);
            details.put("total_resolved", totalResolved);
            details.put("total_abandoned", totalAbandoned);
            details.put("contexts", contextDetails);

            // Find oldest failure across all contexts
            Long oldestFailureAgeMinutes = null;
            for (DLQHealthProvider provider : dlqHealthProviders) {
                Optional<LocalDateTime> pendingTime = provider.getOldestFailureTime(DLQStatus.PENDING);
                Optional<LocalDateTime> retryingTime = provider.getOldestFailureTime(DLQStatus.RETRYING);

                LocalDateTime oldest = Stream.of(pendingTime, retryingTime)
                        .filter(Optional::isPresent)
                        .map(Optional::get)
                        .min(LocalDateTime::compareTo)
                        .orElse(null);

                if (oldest != null) {
                    Duration age = Duration.between(oldest, LocalDateTime.now());
                    long ageMinutes = age.toMinutes();
                    if (oldestFailureAgeMinutes == null || ageMinutes > oldestFailureAgeMinutes) {
                        oldestFailureAgeMinutes = ageMinutes;
                    }
                }
            }

            if (oldestFailureAgeMinutes != null) {
                details.put("oldest_failure_age_minutes", oldestFailureAgeMinutes);
            }

            // Calculate sequence lag (oldest pending across all contexts)
            Long sequenceLag = null;
            Long oldestPendingSequence = null;

            for (DLQHealthProvider provider : dlqHealthProviders) {
                Optional<Long> sequence = provider.getOldestPendingSequence();
                if (sequence.isPresent()) {
                    long seq = sequence.get();
                    if (oldestPendingSequence == null || seq < oldestPendingSequence) {
                        oldestPendingSequence = seq;
                    }
                }
            }

            if (oldestPendingSequence != null) {
                long latestSequence = eventStore.getLatestGlobalSequence();
                sequenceLag = latestSequence - oldestPendingSequence;

                details.put("oldest_failure_sequence", oldestPendingSequence);
                details.put("latest_event_sequence", latestSequence);
                details.put("sequence_lag", sequenceLag);
            }

            // Determine health status
            if (isDown(totalDlqSize, oldestFailureAgeMinutes, sequenceLag)) {
                return Health.down()
                        .withDetails(details)
                        .build();
            } else if (isDegraded(totalDlqSize, oldestFailureAgeMinutes, sequenceLag)) {
                return Health.status("DEGRADED")
                        .withDetails(details)
                        .build();
            } else {
                return Health.up()
                        .withDetails(details)
                        .build();
            }

        } catch (Exception e) {
            return Health.down()
                    .withException(e)
                    .build();
        }
    }

    private boolean isDown(long dlqSize, Long oldestAgeMinutes, Long sequenceLag) {
        if (dlqSize >= MAX_DLQ_SIZE_CRITICAL) {
            return true;
        }
        if (oldestAgeMinutes != null && oldestAgeMinutes >= MAX_FAILURE_AGE_MINUTES_CRITICAL) {
            return true;
        }
        if (sequenceLag != null && sequenceLag >= MAX_SEQUENCE_LAG_CRITICAL) {
            return true;
        }
        return false;
    }

    private boolean isDegraded(long dlqSize, Long oldestAgeMinutes, Long sequenceLag) {
        if (dlqSize >= MAX_DLQ_SIZE_WARNING) {
            return true;
        }
        if (oldestAgeMinutes != null && oldestAgeMinutes >= MAX_FAILURE_AGE_MINUTES_WARNING) {
            return true;
        }
        if (sequenceLag != null && sequenceLag >= MAX_SEQUENCE_LAG_WARNING) {
            return true;
        }
        return false;
    }
}
