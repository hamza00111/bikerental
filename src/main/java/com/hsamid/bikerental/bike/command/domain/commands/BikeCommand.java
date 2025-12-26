package com.hsamid.bikerental.bike.command.domain.commands;

import com.hsamid.bikerental.common.domain.Command;

/**
 * Sealed interface for all bike-related commands.
 */
public sealed interface BikeCommand extends Command
    permits
        RegisterBikeCommand,
        MarkBikeForMaintenanceCommand,
        CompleteBikeMaintenanceCommand,
        RetireBikeCommand,
        UpdateBikeLocationCommand
{

    /**
     * All bike commands target a bike aggregate.
     *
     * @return the bike ID this command targets
     */
    String bikeId();

    /**
     * Default implementation of getAggregateId() for all bike commands.
     * This enables logging and routing based on aggregate ID.
     */
    @Override
    default String getAggregateId() {
        return bikeId();
    }

    void validate();
}
