package com.hsamid.bikerental.bike.command.domain.commands;

import com.hsamid.bikerental.common.domain.exception.InvalidCommandException;

import java.util.UUID;

public record CompleteBikeMaintenanceCommand(
        String bikeId,
        String correlationId,
        String causationId,
        String commandId
) implements BikeCommand {

    public CompleteBikeMaintenanceCommand {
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
        if (bikeId == null) throw new InvalidCommandException("Bike ID cannot be null");
        if (correlationId == null) throw new InvalidCommandException("Correlation ID cannot be null");
    }
}
