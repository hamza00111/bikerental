package com.hsamid.bikerental.common.domain;

import com.hsamid.bikerental.bike.command.infrastructure.eventstore.ConcurrencyException;

import java.util.List;

/**
 * Event Store interface for persisting and retrieving domain events.
 * This is the core of event sourcing - all aggregate state changes are stored as events.
 *
 * Key principles:
 * - Append-only: Events are never updated or deleted
 * - Optimistic locking: expectedVersion prevents concurrent modification
 * - Event streams: Each aggregate has its own stream of events
 */
public interface EventStore {

    /**
     * Save new events for an aggregate with optimistic locking.
     *
     * @param aggregateId The aggregate identifier
     * @param events List of new events to persist
     * @param expectedVersion Expected current version of the aggregate (-1 for new aggregates)
     * @throws ConcurrencyException if expectedVersion doesn't match actual version
     */
    void saveEvents(String aggregateId, List<DomainEvent> events, long expectedVersion);

    /**
     * Retrieve all events for an aggregate.
     *
     * @param aggregateId The aggregate identifier
     * @return List of all events in chronological order
     */
    List<DomainEvent> getEventsForAggregate(String aggregateId);

    /**
     * Retrieve events for an aggregate starting from a specific version.
     * Useful when loading from a snapshot.
     *
     * @param aggregateId The aggregate identifier
     * @param fromVersion Start from this version (inclusive)
     * @return List of events from the specified version onwards
     */
    List<DomainEvent> getEventsForAggregate(String aggregateId, long fromVersion);
}
