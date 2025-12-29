package com.hsamid.bikerental.common.domain;

import com.hsamid.bikerental.common.messaging.EventContext;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Base class for all domain events in the system.
 */
@Getter
public abstract class DomainEvent {

    private final String eventId;
    private final String aggregateId;
    private final LocalDateTime occurredOn;
    private final int eventVersion;

    private final String correlationId;
    private final String causationId;

    /**
     * Constructor for creating new events (business logic).
     * Automatically extracts correlationId and causationId from EventContext.
     *
     * @param aggregateId the aggregate ID this event relates to
     */
    protected DomainEvent(String aggregateId) {
        this.eventId = UUID.randomUUID().toString();
        this.aggregateId = aggregateId;
        this.occurredOn = LocalDateTime.now();
        this.eventVersion = 1;
        this.correlationId = EventContext.getCorrelationId();
        this.causationId = EventContext.getCausationId();
    }

    /**
     * Constructor for creating new events with specific version (business logic).
     * Automatically extracts correlationId and causationId from EventContext.
     *
     * @param aggregateId  the aggregate ID this event relates to
     * @param eventVersion the event version number
     */
    protected DomainEvent(String aggregateId, int eventVersion) {
        this.eventId = UUID.randomUUID().toString();
        this.aggregateId = aggregateId;
        this.occurredOn = LocalDateTime.now();
        this.eventVersion = eventVersion;
        this.correlationId = EventContext.getCorrelationId();
        this.causationId = EventContext.getCausationId();
    }

    /**
     * Constructor for creating new events with explicit correlation/causation IDs.
     *
     * @param aggregateId   the aggregate ID this event relates to
     * @param correlationId the correlation ID
     * @param causationId   the causation ID
     */
    protected DomainEvent(String aggregateId, String correlationId, String causationId) {
        this.eventId = UUID.randomUUID().toString();
        this.aggregateId = aggregateId;
        this.occurredOn = LocalDateTime.now();
        this.eventVersion = 1;
        this.correlationId = correlationId;
        this.causationId = causationId;
    }

    /**
     * Constructor for Jackson deserialization from event store.
     *
     * @param eventId       the unique event ID
     * @param aggregateId   the aggregate ID this event relates to
     * @param occurredOn    when the event occurred
     * @param eventVersion  the event version number
     * @param correlationId the correlation ID (null for old events)
     * @param causationId   the causation ID (null for root events)
     */
    protected DomainEvent(
        String eventId,
        String aggregateId,
        LocalDateTime occurredOn,
        int eventVersion,
        String correlationId,
        String causationId
    ) {
        this.eventId = eventId;
        this.aggregateId = aggregateId;
        this.occurredOn = occurredOn;
        this.eventVersion = eventVersion;
        this.correlationId = correlationId;
        this.causationId = causationId;
    }

    /**
     * Get the simple class name of this event.
     * Used for logging and debugging.
     *
     * @return the event type (e.g., "BikeRegisteredEvent")
     */
    public String getEventType() {
        return this.getClass().getSimpleName();
    }
}
