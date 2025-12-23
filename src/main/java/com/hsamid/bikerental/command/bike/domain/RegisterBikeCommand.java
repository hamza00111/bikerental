package com.hsamid.bikerental.command.bike.domain;

import com.hsamid.bikerental.common.domain.Command;
import com.hsamid.bikerental.common.valueobjects.BikeType;
import com.hsamid.bikerental.common.valueobjects.Location;

/**
 * Command to register a new bike in the system.
 * This is the intent to add a bike to the inventory.
 */
public record RegisterBikeCommand(String bikeId, BikeType bikeType, Location location) implements Command {
}
