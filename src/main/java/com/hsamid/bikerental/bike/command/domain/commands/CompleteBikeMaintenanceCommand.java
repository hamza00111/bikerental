package com.hsamid.bikerental.bike.command.domain.commands;

import com.hsamid.bikerental.common.domain.exception.InvalidCommandException;

public record CompleteBikeMaintenanceCommand(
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
        if (bikeId == null) throw new InvalidCommandException("Bike ID cannot be null");
        if (correlationId == null) throw new InvalidCommandException("Correlation ID cannot be null");
    }
}
