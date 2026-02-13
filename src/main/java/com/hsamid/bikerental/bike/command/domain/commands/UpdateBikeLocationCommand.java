package com.hsamid.bikerental.bike.command.domain.commands;


import com.hsamid.bikerental.bike.command.domain.exception.InvalidLocationException;
import com.hsamid.bikerental.common.domain.exception.InvalidCommandException;
import com.hsamid.bikerental.common.valueobjects.bike.Location;

import java.util.UUID;

public record UpdateBikeLocationCommand(
        String bikeId,
        double longitude,
        double latitude,
        String correlationId,
        String causationId,
        String commandId
) implements BikeCommand {

    public UpdateBikeLocationCommand {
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
        if (bikeId == null) throw new IllegalArgumentException("Bike ID cannot be null");
        if (correlationId == null) throw new IllegalArgumentException("Correlation ID cannot be null");
        try {
            Location.validate(longitude, latitude);
        } catch (InvalidLocationException e) {
            throw new InvalidCommandException(e.getLocalizedMessage());
        }
    }
}
