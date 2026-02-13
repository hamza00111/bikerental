package com.hsamid.bikerental.bike.command.domain.commands;

import java.util.UUID;

public record MarkBikeForMaintenanceCommand(
        String bikeId,
        String correlationId,
        String causationId,
        String commandId
) implements BikeCommand {

    public MarkBikeForMaintenanceCommand {
        if (commandId == null) {
            commandId = UUID.randomUUID().toString();
        }
    }

    @Override
    public String getCommandId() {
        return commandId;
    }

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
