package com.hsamid.bikerental.common.domain;

/**
 * Base interface for all commands in the system.
 * Commands represent intentions to change system state.
 *
 * Note: This is NOT sealed because Java sealed classes require permitted types
 * to be in the same package. Instead, each bounded context creates a sealed
 * sub-interface (e.g., BikeCommand) that provides compile-time exhaustiveness
 * checking within that context.
 *
 * Design Pattern:
 * - Command (open) - base interface in common.domain
 *   └── BikeCommand (sealed) - sealed interface in bike.command.domain.commands
 *       ├── RegisterBikeCommand
 *       ├── MarkBikeForMaintenanceCommand
 *       └── ...
 *
 * This gives us:
 * - Compile-time exhaustiveness within each bounded context
 * - Flexibility to add new bounded contexts without modifying common code
 * - Proper DDD package structure
 */
public interface Command {

    /**
     * Get the aggregate ID this command targets.
     * Useful for routing, logging, and correlation.
     *
     * @return the aggregate ID (e.g., bikeId, rentalId, userId)
     */
    String getAggregateId();
}
