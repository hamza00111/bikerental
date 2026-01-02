package com.hsamid.bikerental.common.monitoring;

import com.hsamid.bikerental.common.messaging.dlq.DLQStatus;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Interface for providing DLQ health metrics from a bounded context.
 * Enables aggregated health monitoring without coupling common module to specific contexts.
 *
 * Each bounded context (bike, user, etc.) implements this to expose its DLQ health.
 */
public interface DLQHealthProvider {

    /**
     * Get the name of the context this provider represents (e.g., "bike", "user").
     */
    String getContextName();

    /**
     * Count failed projections by status.
     */
    long countByStatus(DLQStatus status);

    /**
     * Get the timestamp of the oldest failure with the given status.
     */
    Optional<LocalDateTime> getOldestFailureTime(DLQStatus status);

    /**
     * Get the global sequence number of the oldest pending failure.
     * Used to calculate projection lag.
     */
    Optional<Long> getOldestPendingSequence();
}
