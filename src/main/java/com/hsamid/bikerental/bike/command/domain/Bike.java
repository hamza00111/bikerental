package com.hsamid.bikerental.bike.command.domain;

import com.hsamid.bikerental.bike.command.domain.events.*;
import com.hsamid.bikerental.bike.command.domain.exception.InvalidBikeStateException;
import com.hsamid.bikerental.common.domain.AggregateRoot;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.valueobjects.Money;
import com.hsamid.bikerental.common.valueobjects.bike.BikeStatus;
import com.hsamid.bikerental.common.valueobjects.bike.BikeType;
import com.hsamid.bikerental.common.valueobjects.bike.Location;
import lombok.Getter;

import java.util.List;
import java.util.Objects;

/**
 * Bike Aggregate Root.
 */
@Getter
public class Bike extends AggregateRoot {

    private String bikeId;
    private BikeType bikeType;
    private Location location;
    private BikeStatus status;
    private String model;
    private String description;
    private Money pricePerHour;
    private Money pricePerDay;
    private Double averageRating;
    private Integer totalReviews;
    private String imageUrl;

    /**
     * Private constructor - forces use of static factory methods.
     * Ensures aggregate ID is always set and never null.
     */
    private Bike(String bikeId) {
        super(bikeId);
        this.bikeId = bikeId;
    }

    /**
     * Static factory method for registering a NEW bike.
     * This is the entry point for creating bikes through business logic.
     * Generates a BikeRegisteredEvent.
     * Correlation and causation IDs are extracted from EventContext.
     *
     * @param bikeId   Unique identifier for the bike
     * @param bikeType Type of bike (MOUNTAIN, CITY, etc.)
     * @param location Initial GPS location
     * @return New Bike aggregate with BikeRegisteredEvent applied
     */
    public static Bike register(String bikeId,
                                BikeType bikeType,
                                Location location,
                                String model,
                                String description,
                                Money pricePerHour,
                                Money pricePerDay,
                                String imageUrl) {
        Bike bike = new Bike(bikeId);
        bike.applyEvent(new BikeRegisteredEvent(
                bikeId,
                bikeType,
                location,
                model,
                description,
                pricePerHour,
                pricePerDay,
                imageUrl
        ));
        return bike;
    }

    /**
     * Static factory method for rehydrating an EXISTING bike from event history.
     * This is called by the repository when loading from the event store.
     *
     * @param bikeId  The aggregate ID
     * @param history Historical events for this bike
     * @return Bike aggregate with state rebuilt from events
     */
    public static Bike fromHistory(String bikeId, List<DomainEvent> history) {
        Objects.requireNonNull(bikeId, "Bike ID cannot be null");
        Objects.requireNonNull(history, "Event history cannot be null");
        if (history.isEmpty()) {
            throw new IllegalArgumentException("Cannot rehydrate bike with empty event history");
        }

        Bike bike = new Bike(bikeId);
        bike.loadFromHistory(history);
        return bike;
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
                    "mark for maintenance",
                    "Only AVAILABLE bikes can be marked for maintenance"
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
                    "complete maintenance",
                    "Only bikes in MAINTENANCE can complete maintenance"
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
                    "retire bike",
                    "Bike is already retired"
            );
        }
        if (status == BikeStatus.IN_USE) {
            throw new InvalidBikeStateException(
                    bikeId,
                    status,
                    "retire bike",
                    "Bike is currently in use"
            );
        }

        BikeRetiredEvent event = new BikeRetiredEvent(bikeId);
        applyEvent(event);
    }

    /**
     * Update the pricing of the bike.
     * @param newPricePerHour new hourly price
     * @param newPricePerDay new daily price
     */
    public void updatePricing(
            Money newPricePerHour,
            Money newPricePerDay
    ) {
        if (status == BikeStatus.RETIRED) {
            throw new InvalidBikeStateException(
                    bikeId,
                    status,
                    "update pricing",
                    "Cannot update pricing of retired bike"
            );
        }

        BikePricingUpdatedEvent event = new BikePricingUpdatedEvent(
                bikeId,
                newPricePerHour,
                newPricePerDay
        );
        applyEvent(event);
    }

    public void updateDetails(String model,
                              String description,
                              String imageUrl) {
        if (status == BikeStatus.RETIRED) {
            throw new InvalidBikeStateException(
                    bikeId,
                    status,
                    "update details",
                    "Cannot update details of retired bike"
            );
        }

        BikeDetailsUpdatedEvent event = new BikeDetailsUpdatedEvent(bikeId, model, description, imageUrl);
        applyEvent(event);
    }

    /**
     * * Update the GPS location of the bike.
     */
    public void updateLocation(double longitude, double latitude) {
        if (status == BikeStatus.RETIRED) {
            throw new InvalidBikeStateException(
                    bikeId,
                    status,
                    "update location",
                    "Cannot update location of retired bike"
            );
        }

        BikeLocationUpdatedEvent event = new BikeLocationUpdatedEvent(bikeId, longitude, latitude);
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
        if (!(event instanceof BikeEvent bikeEvent)) {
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
            case BikeLocationUpdatedEvent e -> apply(e);
            case BikePricingUpdatedEvent e -> apply(e);
            case BikeDetailsUpdatedEvent e -> apply(e);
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
        this.model = event.getModel();
        this.description = event.getDescription();
        this.pricePerHour = event.getPricePerHour();
        this.pricePerDay = event.getPricePerDay();
        this.imageUrl = event.getImageUrl();
        this.averageRating = 0.0;
        this.totalReviews = 0;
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

    private void apply(BikeLocationUpdatedEvent event) {
        this.location = new Location(event.getLongitude(), event.getLatitude());
    }

    private void apply(BikePricingUpdatedEvent event) {
        this.pricePerHour = event.getPricePerHour();
        this.pricePerDay = event.getPricePerDay();
    }

    private void apply(BikeDetailsUpdatedEvent event) {
        this.model = event.getModel();
        this.description = event.getDescription();
        this.imageUrl = event.getImageUrl();
    }

}