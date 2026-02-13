package com.hsamid.bikerental.bike.command.domain.commands;

import com.hsamid.bikerental.common.valueobjects.Money;

import java.util.UUID;

public record UpdateBikePricingCommand(
        String bikeId,
        Money pricePerHour,
        Money pricePerDay,
        String correlationId,
        String causationId,
        String commandId
) implements BikeCommand {

    public UpdateBikePricingCommand {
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
        if (pricePerHour == null) throw new IllegalArgumentException("Price per hour cannot be null");
        if (pricePerDay == null) throw new IllegalArgumentException("Price per day cannot be null");
    }
}
