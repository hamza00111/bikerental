package com.hsamid.bikerental.bike.command.domain.commands;

public record CompleteBikeMaintenanceCommand(String bikeId) implements BikeCommand {
}
