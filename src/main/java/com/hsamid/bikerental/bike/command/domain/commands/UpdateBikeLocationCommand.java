package com.hsamid.bikerental.bike.command.domain.commands;


import com.hsamid.bikerental.common.valueobjects.Location;

public record UpdateBikeLocationCommand(
        String bikeId,
        double longitude,
        double latitude,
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
        if (correlationId == null) throw new IllegalArgumentException("Correlation ID cannot be null");
        Location.validate(longitude, latitude);
    }
}
