package com.hsamid.bikerental.bike.command.domain.commands;

public record MarkBikeForMaintenanceCommand(String bikeId) implements BikeCommand {

}
