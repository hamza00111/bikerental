package com.hsamid.bikerental.common.domain;

import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Base class for all domain events in the system.
 * Events represent immutable facts that have happened in the domain.
 */
@Getter
public abstract class DomainEvent {

    private final String eventId;
    private final String aggregateId;
    private final LocalDateTime occurredOn;
    private final int eventVersion;

    /**
     * Constructor for creating new events (business logic).
     *
     * @param aggregateId the aggregate ID this event relates to
     */
    protected DomainEvent(String aggregateId) {
        this.eventId = UUID.randomUUID().toString();
        this.aggregateId = aggregateId;
        this.occurredOn = LocalDateTime.now();
        this.eventVersion = 1;
    }

    /**
     * Constructor for creating new events with specific version (business logic).
     *
     * @param aggregateId  the aggregate ID this event relates to
     * @param eventVersion the event version number
     */
    protected DomainEvent(String aggregateId, int eventVersion) {
        this.eventId = UUID.randomUUID().toString();
        this.aggregateId = aggregateId;
        this.occurredOn = LocalDateTime.now();
        this.eventVersion = eventVersion;
    }

    /**
     * Constructor for Jackson deserialization from event store.
     *
     * @param eventId      the unique event ID
     * @param aggregateId  the aggregate ID this event relates to
     * @param occurredOn   when the event occurred
     * @param eventVersion the event version number
     */
    protected DomainEvent(
        String eventId,
        String aggregateId,
        LocalDateTime occurredOn,
        int eventVersion
    ) {
        this.eventId = eventId;
        this.aggregateId = aggregateId;
        this.occurredOn = occurredOn;
        this.eventVersion = eventVersion;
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
