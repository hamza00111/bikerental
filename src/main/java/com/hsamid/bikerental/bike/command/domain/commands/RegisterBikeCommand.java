package com.hsamid.bikerental.bike.command.domain.commands;

import com.hsamid.bikerental.common.valueobjects.Money;
import com.hsamid.bikerental.common.valueobjects.bike.BikeType;
import com.hsamid.bikerental.common.valueobjects.bike.Location;

/**
 * Command to register a new bike in the system.
 * This is the intent to add a bike to the inventory.
 */
public record RegisterBikeCommand(
        String bikeId,
        BikeType bikeType,
        Location location,
        String model,
        String description,
        Money pricePerHour,
        Money pricePerDay,
        String imageUrl,
        String correlationId,
        String causationId
) implements BikeCommand {

    @Override
    public String getCorrelationId() {
        return correlationId;
    }

    @Override
    public String getCausationId() {
        return causationId;
    }

    @Override
    public void validate() {
        if (bikeId == null) throw new IllegalArgumentException("Bike ID cannot be null");
        if (bikeType == null) throw new IllegalArgumentException("Bike type cannot be null");
        if (location == null) throw new IllegalArgumentException("Location cannot be null");
        if (correlationId == null) throw new IllegalArgumentException("Correlation ID cannot be null");
        if (model == null) throw new IllegalArgumentException("Model cannot be null");
        if (pricePerHour == null) throw new IllegalArgumentException("Price per hour cannot be null");
        if (pricePerDay == null) throw new IllegalArgumentException("Price per day cannot be null");
        Location.validate(location.latitude(), location.longitude());
    }
}
