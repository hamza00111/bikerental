package com.hsamid.bikerental.common.domain;

import com.hsamid.bikerental.common.domain.exception.ConcurrencyException;

import java.util.List;

/**
 * Event Store interface for persisting and retrieving domain events.
 * This is the core of event sourcing - all aggregate state changes are stored as events.
 */
public interface EventStore<T> {

    /**
     * Save new events for an aggregate with optimistic locking.
     *
     * @param aggregateId The aggregate identifier
     * @param events List of new events to persist
     * @param expectedVersion Expected current version of the aggregate (-1 for new aggregates)
     * @throws ConcurrencyException if expectedVersion doesn't match actual version
     */
    void saveEvents(T aggregateId, List<DomainEvent> events, long expectedVersion);

    /**
     * Retrieve all events for an aggregate.
     *
     * @param aggregateId The aggregate identifier
     * @return List of all events in chronological order
     */
    List<DomainEvent> getEventsForAggregate(T aggregateId);

    /**
     * Retrieve events for an aggregate starting from a specific version.
     * Useful when loading from a snapshot.
     *
     * @param aggregateId The aggregate identifier
     * @param fromVersion Start from this version (inclusive)
     * @return List of events from the specified version onwards
     */
    List<DomainEvent> getEventsForAggregate(T aggregateId, long fromVersion);

    /**
     * Retrieve events by global sequence range.
     * Used for rebuilding read models in correct temporal order across all aggregates.
     *
     * @param fromSequence Start from this global sequence (inclusive)
     * @param toSequence End at this global sequence (inclusive)
     * @return List of events ordered by global sequence
     */
    List<DomainEvent> getEventsByGlobalSequence(long fromSequence, long toSequence);

    /**
     * Get the latest global sequence number.
     * Used to track progress when rebuilding read models.
     *
     * @return The highest global sequence number in the event store, or 0 if empty
     */
    long getLatestGlobalSequence();

    /**
     * Get the global sequence number for a specific event.
     * Used when storing failed events to DLQ to preserve ordering information.
     *
     * @param eventId The event identifier
     * @return The global sequence number, or null if event not found
     */
    Long getGlobalSequenceByEventId(String eventId);
}
