package com.hsamid.bikerental.common.messaging.dlq;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/**
 * Represents a failed event projection stored in the Dead Letter Queue.
 * Captures all necessary information for debugging, retrying, and monitoring failed events.
 */
@Document(collection = "projection_dead_letter_queue")
@Getter
@Setter
@NoArgsConstructor
public class FailedProjection {

    @Id
    private String id;

    @Indexed
    private String eventId;

    @Indexed
    private Long globalSequence;

    private String eventType;
    private String aggregateId;
    private String correlationId;
    private String causationId;
    private String handlerName;

    /**
     * Serialized DomainEvent as JSON for replay purposes.
     */
    private String eventData;

    private String errorMessage;
    private String stackTrace;

    private LocalDateTime failedAt;
    private Integer retryCount;

    @Indexed
    private DLQStatus status;

    private LocalDateTime lastRetryAt;
    private LocalDateTime resolvedAt;

    public FailedProjection(String eventId, Long globalSequence, String eventType,
                          String aggregateId, String correlationId, String causationId,
                          String handlerName, String eventData, String errorMessage,
                          String stackTrace) {
        this.eventId = eventId;
        this.globalSequence = globalSequence;
        this.eventType = eventType;
        this.aggregateId = aggregateId;
        this.correlationId = correlationId;
        this.causationId = causationId;
        this.handlerName = handlerName;
        this.eventData = eventData;
        this.errorMessage = errorMessage;
        this.stackTrace = stackTrace;
        this.failedAt = LocalDateTime.now();
        this.retryCount = 0;
        this.status = DLQStatus.PENDING;
    }

    // Helper methods

    public void incrementRetryCount() {
        if (this.retryCount == null) {
            this.retryCount = 0;
        }
        this.retryCount++;
        this.lastRetryAt = LocalDateTime.now();
    }

    public void markAsRetrying() {
        this.status = DLQStatus.RETRYING;
    }

    public void markAsResolved() {
        this.status = DLQStatus.RESOLVED;
        this.resolvedAt = LocalDateTime.now();
    }

    public void markAsAbandoned() {
        this.status = DLQStatus.ABANDONED;
        this.resolvedAt = LocalDateTime.now();
    }
}
