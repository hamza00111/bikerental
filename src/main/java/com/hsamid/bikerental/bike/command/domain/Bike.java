package com.hsamid.bikerental.bike.command.domain;

import com.hsamid.bikerental.bike.command.domain.events.BikeMaintenanceCompletedEvent;
import com.hsamid.bikerental.bike.command.domain.events.BikeMarkedForMaintenanceEvent;
import com.hsamid.bikerental.bike.command.domain.events.BikeRegisteredEvent;
import com.hsamid.bikerental.bike.command.domain.events.BikeRetiredEvent;
import com.hsamid.bikerental.bike.command.domain.exception.InvalidBikeStateException;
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
        applyEvent(new BikeRegisteredEvent(bikeId, bikeType, location));
    }

    /**
     * Empty constructor for rehydration from event history.
     * Used when loading an aggregate from the event store.
     */
    public Bike() {
    }

    /**
     * Mark bike for maintenance.
     * Business rule: Only AVAILABLE bikes can be marked for maintenance.
     */
    public void markAsMaintenanceStarted() {
        if (status != BikeStatus.AVAILABLE) {
            throw new InvalidBikeStateException(
                bikeId,
                status,
                "mark for maintenance"
            );
        }

        BikeMarkedForMaintenanceEvent event = new BikeMarkedForMaintenanceEvent(bikeId);
        applyEvent(event);
    }

    /**
     * Complete maintenance and make bike available.
     * Business rule: Only bikes in MAINTENANCE can complete maintenance.
     */
    public void completeMaintenance() {
        if (status != BikeStatus.MAINTENANCE) {
            throw new InvalidBikeStateException(
                bikeId,
                status,
                "complete maintenance"
            );
        }

        BikeMaintenanceCompletedEvent event = new BikeMaintenanceCompletedEvent(bikeId);
        applyEvent(event);
    }

    /**
     * Retire the bike from service.
     * Business rule: Cannot retire a bike that is already retired or currently in use.
     */
    public void retire() {
        if (status == BikeStatus.RETIRED) {
            throw new InvalidBikeStateException(
                bikeId,
                status,
                "retire bike"
            );
        }
        if (status == BikeStatus.IN_USE) {
            throw new InvalidBikeStateException(
                bikeId,
                status,
                "retire bike (currently in use)"
            );
        }

        BikeRetiredEvent event = new BikeRetiredEvent(bikeId);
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
        if (!(event instanceof com.hsamid.bikerental.bike.command.domain.events.BikeEvent bikeEvent)) {
            throw new IllegalArgumentException(
                "Bike aggregate can only apply BikeEvents, received: " +
                event.getClass().getName()
            );
        }

        switch (bikeEvent) {
            case BikeRegisteredEvent e -> apply(e);
            case BikeMarkedForMaintenanceEvent e -> apply(e);
            case BikeMaintenanceCompletedEvent e -> apply(e);
            case BikeRetiredEvent e -> apply(e);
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

    private void apply(BikeMaintenanceCompletedEvent event) {
        this.status = BikeStatus.AVAILABLE;
    }

    private void apply(BikeRetiredEvent event) {
        this.status = BikeStatus.RETIRED;
    }

}
