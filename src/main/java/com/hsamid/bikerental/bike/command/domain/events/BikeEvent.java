package com.hsamid.bikerental.bike.command.domain.events;

import com.hsamid.bikerental.common.domain.DomainEvent;

import java.time.LocalDateTime;

/**
 * Sealed abstract class for all bike-related domain events.
 */
public sealed abstract class BikeEvent extends DomainEvent
        permits BikeDetailsUpdatedEvent, BikeLocationUpdatedEvent, BikeMaintenanceCompletedEvent,
        BikeMarkedForMaintenanceEvent, BikePricingUpdatedEvent, BikeRegisteredEvent, BikeRetiredEvent {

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
     * @param eventId       the unique event ID
     * @param aggregateId   the bike ID
     * @param occurredOn    when the event occurred
     * @param eventVersion  the event version number
     * @param correlationId the correlation ID (null for old events)
     * @param causationId   the causation ID (null for root events)
     */
    protected BikeEvent(
            String eventId,
            String aggregateId,
            LocalDateTime occurredOn,
            int eventVersion,
            String correlationId,
            String causationId
    ) {
        super(eventId, aggregateId, occurredOn, eventVersion, correlationId, causationId);
    }

    /**
     * Returns the aggregate type for all bike events.
     *
     * @return "Bike"
     */
    @Override
    public String getAggregateType() {
        return "Bike";
    }
}
