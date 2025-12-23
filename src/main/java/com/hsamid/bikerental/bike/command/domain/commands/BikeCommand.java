package com.hsamid.bikerental.bike.command.domain.commands;

import com.hsamid.bikerental.common.domain.Command;

/**
 * Sealed interface for all bike-related commands.
 *
 * The permits clause ensures compile-time exhaustiveness checking -
 * if you add a new bike command, the compiler will force you to handle it
 * in the CommandBus dispatcher.
 *
 * Benefits:
 * - Compiler errors if new command not handled in PatternMatchingCommandBus
 * - Impossible to forget to wire a command handler
 * - No manual registration needed
 * - Better IDE support for refactoring
 */
public sealed interface BikeCommand extends Command
    permits
        RegisterBikeCommand,
        MarkBikeForMaintenanceCommand,
        CompleteBikeMaintenanceCommand,
        RetireBikeCommand {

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
}
