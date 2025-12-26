package com.hsamid.bikerental.bike.command.domain.commands;

public record MarkBikeForMaintenanceCommand(
        String bikeId,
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
        if (bikeId == null) {
            throw new IllegalArgumentException("Bike ID cannot be null");
        }
        if (correlationId == null) {
            throw new IllegalArgumentException("Correlation ID cannot be null");
        }
    }
}
