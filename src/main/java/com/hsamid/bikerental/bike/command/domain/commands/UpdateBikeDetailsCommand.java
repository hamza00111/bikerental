package com.hsamid.bikerental.bike.command.domain.commands;

import org.apache.commons.lang3.StringUtils;

import java.util.UUID;

public record UpdateBikeDetailsCommand(
        String bikeId,
        String model,
        String description,
        String imageUrl,
        String correlationId,
        String causationId,
        String commandId
) implements BikeCommand {

    public UpdateBikeDetailsCommand {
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
        if (StringUtils.isBlank(bikeId)) throw new IllegalArgumentException("Bike ID cannot be null");
        if (StringUtils.isBlank(model)) throw new IllegalArgumentException("Model cannot be null");
        if (StringUtils.isBlank(description)) throw new IllegalArgumentException("Description cannot be null");
        if (StringUtils.isBlank(correlationId)) throw new IllegalArgumentException("Correlation ID cannot be null");
    }
}
