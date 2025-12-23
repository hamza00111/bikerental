package com.hsamid.bikerental.bike.command.domain.commands;

public record RetireBikeCommand(String bikeId) implements BikeCommand {
}
