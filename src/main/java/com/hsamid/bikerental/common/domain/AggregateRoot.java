package com.hsamid.bikerental.common.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Base class for all aggregates in the system.
 * Implements event sourcing pattern where aggregate state is derived from events.
 *
 * Key concepts:
 * - Aggregates are never saved directly, only their events are persisted
 * - State is reconstructed by replaying events from the event store
 * - New events are tracked as "uncommitted" until persisted
 * - Version number is used for optimistic locking
 */
public abstract class AggregateRoot {
    private String aggregateId;
    private long version = -1;
    private final List<DomainEvent> uncommittedEvents = new ArrayList<>();

    /**
     * Apply a new event to the aggregate.
     * This is called when business logic generates a new event.
     * The event is added to uncommitted events and state is updated.
     */
    protected void applyEvent(DomainEvent event) {
        applyChange(event, true);
    }

    /**
     * Internal method to apply an event to aggregate state.
     *
     * @param event The event to apply
     * @param isNew True if this is a new event, false if replaying from history
     */
    private void applyChange(DomainEvent event, boolean isNew) {
        this.apply(event);

        if (isNew) {
            uncommittedEvents.add(event);
        }
    }

    /**
     * Load aggregate state from event history.
     * This is the core of event sourcing - rebuilding state by replaying events.
     *
     * @param events Historical events for this aggregate
     */
    public void loadFromHistory(List<DomainEvent> events) {
        for (DomainEvent event : events) {
            applyChange(event, false);
            version++;
        }
    }

    /**
     * Get all uncommitted events that need to be persisted.
     *
     * @return Immutable list of uncommitted events
     */
    public List<DomainEvent> getUncommittedEvents() {
        return List.copyOf(uncommittedEvents);
    }

    /**
     * Clear uncommitted events after they have been persisted.
     * Called by the repository after successful save.
     */
    public void markEventsAsCommitted() {
        uncommittedEvents.clear();
    }

    /**
     * Apply an event to the aggregate's internal state.
     * Each aggregate must implement this to handle its specific events.
     *
     * @param event The event to apply
     */
    protected abstract void apply(DomainEvent event);

    // Getters and setters

    public String getAggregateId() {
        return aggregateId;
    }

    protected void setAggregateId(String aggregateId) {
        this.aggregateId = aggregateId;
    }

    public long getVersion() {
        return version;
    }

    protected void setVersion(long version) {
        this.version = version;
    }
}
