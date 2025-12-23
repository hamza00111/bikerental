package com.hsamid.bikerental.bike.command.domain.events;

import com.hsamid.bikerental.common.domain.DomainEvent;

import java.time.LocalDateTime;

/**
 * Sealed abstract class for all bike-related domain events.
 *
 * The permits clause ensures compile-time exhaustiveness checking -
 * if you add a new bike event, the compiler will force you to handle it
 * in the aggregate's apply() method.
 *
 * CRITICAL FOR EVENT SOURCING:
 * - The event store handles type information separately (stores class name in event_type column)
 * - Events are deserialized directly to their concrete type (BikeRegisteredEvent, etc.)
 * - No need for Jackson polymorphic type annotations here
 *
 * Benefits:
 * - Compiler errors if new event not handled in Bike.apply()
 * - Impossible to forget to handle an event during state reconstruction
 * - Better IDE support for refactoring
 * - Backwards compatible with existing events in event store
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
     * Constructor for creating new events with specific version (business logic).
     *
     * @param aggregateId  the bike ID
     * @param eventVersion the event version number
     */
    protected BikeEvent(String aggregateId, int eventVersion) {
        super(aggregateId, eventVersion);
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
