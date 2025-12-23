package com.hsamid.bikerental.command.bike.domain;

import com.hsamid.bikerental.common.domain.Command;

public record MarkBikeForMaintenanceCommand(String bikeId) implements Command {

}
