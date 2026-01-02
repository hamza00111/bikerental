package com.hsamid.bikerental.common.messaging.dlq;

import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.messaging.EventHandler;

/**
 * Interface for writing failed projections to a Dead Letter Queue.
 * Implementations can be context-specific (bike, user, etc.) enabling clean bounded context separation.
 */
public interface DLQWriter {

    /**
     * Save a failed projection to the DLQ.
     *
     * @param event the domain event that failed to project
     * @param handler the event handler that failed
     * @param exception the exception that occurred
     * @param retryCount number of retry attempts before failure
     * @param globalSequence the global sequence number of the event (nullable)
     */
    void saveFailedProjection(
        DomainEvent event,
        EventHandler<?> handler,
        Throwable exception,
        int retryCount,
        Long globalSequence
    );
}
