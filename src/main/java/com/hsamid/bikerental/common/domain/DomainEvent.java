package com.hsamid.bikerental.common.domain;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Base class for all domain events in the system.
 * Events represent facts that have happened in the domain.
 */
public abstract class DomainEvent {
    private final String eventId;
    private final String aggregateId;
    private final LocalDateTime occurredOn;
    private final int eventVersion;

    protected DomainEvent(String aggregateId) {
        this.eventId = UUID.randomUUID().toString();
        this.aggregateId = aggregateId;
        this.occurredOn = LocalDateTime.now();
        this.eventVersion = 1;
    }

    protected DomainEvent(String aggregateId, int eventVersion) {
        this.eventId = UUID.randomUUID().toString();
        this.aggregateId = aggregateId;
        this.occurredOn = LocalDateTime.now();
        this.eventVersion = eventVersion;
    }

    public String getEventId() {
        return eventId;
    }

    public String getAggregateId() {
        return aggregateId;
    }

    public LocalDateTime getOccurredOn() {
        return occurredOn;
    }

    public int getEventVersion() {
        return eventVersion;
    }

    public String getEventType() {
        return this.getClass().getSimpleName();
    }
}
