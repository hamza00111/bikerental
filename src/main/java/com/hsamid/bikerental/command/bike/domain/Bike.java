package com.hsamid.bikerental.command.bike.domain;

import com.hsamid.bikerental.common.domain.AggregateRoot;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.valueobjects.BikeStatus;
import com.hsamid.bikerental.common.valueobjects.BikeType;
import com.hsamid.bikerental.common.valueobjects.Location;
import lombok.Getter;

/**
 * Bike Aggregate Root.
 * Represents a physical bike in the rental system.
 * <p>
 * IMPORTANT: This is event-sourced!
 * - State is never saved directly to the database
 * - Only events are persisted
 * - State is reconstructed by replaying events
 * - Business logic produces events, events update state
 */
@Getter
public class Bike extends AggregateRoot {
    private String bikeId;
    private BikeType bikeType;
    private Location location;
    private BikeStatus status;

    /**
     * Constructor for creating a new bike.
     * This generates a BikeRegisteredEvent.
     *
     * @param bikeId   Unique identifier for the bike
     * @param bikeType Type of bike (MOUNTAIN, CITY, etc.)
     * @param location Initial GPS location
     */
    public Bike(String bikeId, BikeType bikeType, Location location) {
        if (bikeId == null || bikeId.isBlank()) {
            throw new IllegalArgumentException("Bike ID cannot be null or empty");
        }
        if (bikeType == null) {
            throw new IllegalArgumentException("Bike type cannot be null");
        }
        if (location == null) {
            throw new IllegalArgumentException("Location cannot be null");
        }

        // Apply event - this will both:
        // 1. Update the aggregate's internal state
        // 2. Add the event to uncommitted events for persistence
        applyEvent(new BikeRegisteredEvent(bikeId, bikeType, location));
    }

    /**
     * Empty constructor for rehydration from event history.
     * Used when loading an aggregate from the event store.
     */
    public Bike() {
    }

    public void markAsMaintenanceStarted() {
        BikeMarkedForMaintenanceEvent event = new BikeMarkedForMaintenanceEvent(bikeId);
        applyEvent(event);
    }

    /**
     * Apply events to rebuild aggregate state.
     * This is called by the base class when replaying events.
     *
     * @param event The event to apply
     */
    @Override
    protected void apply(DomainEvent event) {
        switch (event) {
            case BikeRegisteredEvent e -> apply(e);
            case BikeMarkedForMaintenanceEvent e -> apply(e);
            // case BikeMaintenanceCompletedEvent e -> apply(e);
            default -> {
                // Unknown event - log but don't fail
                // This allows for forward compatibility
            }
        }
    }

    /**
     * Apply BikeRegisteredEvent to aggregate state.
     * This is the state transition logic.
     */
    private void apply(BikeRegisteredEvent event) {
        this.bikeId = event.getBikeId();
        this.bikeType = event.getBikeType();
        this.location = event.getLocation();
        this.status = BikeStatus.AVAILABLE;

        setAggregateId(event.getBikeId());
    }

    private void apply(BikeMarkedForMaintenanceEvent event) {
        this.status = BikeStatus.MAINTENANCE;
    }

}
