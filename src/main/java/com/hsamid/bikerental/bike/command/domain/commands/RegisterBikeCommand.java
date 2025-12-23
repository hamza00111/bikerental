package com.hsamid.bikerental.bike.command.domain.commands;

import com.hsamid.bikerental.common.valueobjects.BikeType;
import com.hsamid.bikerental.common.valueobjects.Location;

/**
 * Command to register a new bike in the system.
 * This is the intent to add a bike to the inventory.
 */
public record RegisterBikeCommand(String bikeId, BikeType bikeType, Location location) implements BikeCommand {
}
