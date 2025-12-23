package com.hsamid.bikerental.bike.command.domain.events;

import com.hsamid.bikerental.common.domain.DomainEvent;

import java.time.LocalDateTime;

/**
 * Sealed abstract class for all bike-related domain events.
 */
public sealed abstract class BikeEvent extends DomainEvent
    permits
        BikeRegisteredEvent,
        BikeMarkedForMaintenanceEvent,
        BikeMaintenanceCompletedEvent,
        BikeRetiredEvent {

    /**
     * Constructor for creating new events (business logic).
     *
     * @param aggregateId the bike ID
     */
    protected BikeEvent(String aggregateId) {
        super(aggregateId);
    }

    /**
     * Constructor for Jackson deserialization from event store.
     * This is called when replaying events to reconstruct aggregate state.
     *
     * @param eventId      the unique event ID
     * @param aggregateId  the bike ID
     * @param occurredOn   when the event occurred
     * @param eventVersion the event version number
     */
    protected BikeEvent(
        String eventId,
        String aggregateId,
        LocalDateTime occurredOn,
        int eventVersion
    ) {
        super(eventId, aggregateId, occurredOn, eventVersion);
    }
}
