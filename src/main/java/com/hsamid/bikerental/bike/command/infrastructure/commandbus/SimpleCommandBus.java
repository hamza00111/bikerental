package com.hsamid.bikerental.bike.command.infrastructure.commandbus;

import com.hsamid.bikerental.bike.command.application.BikeCommandHandler;
import com.hsamid.bikerental.bike.command.domain.commands.*;
import com.hsamid.bikerental.common.domain.Command;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * CommandBus implementation using Java 21 pattern matching with sealed types.
 *
 * Marked as @Primary to be the default CommandBus bean when multiple implementations exist.
 * This replaces the old SimpleCommandBus with manual registration.
 */
@Component
@Primary
public class SimpleCommandBus implements CommandBus {
    private static final Logger log = LoggerFactory.getLogger(SimpleCommandBus.class);

    private final BikeCommandHandler bikeHandler;

    public SimpleCommandBus(BikeCommandHandler bikeHandler) {
        this.bikeHandler = bikeHandler;
        log.info("Initialized PatternMatchingCommandBus with sealed type checking");
    }

    /**
     * Dispatch a command to its handler using pattern matching.
     * With sealed BikeCommand, the compiler guarantees all bike command types are handled.
     *
     * All exceptions propagate to GlobalExceptionHandler which handles:
     * - BusinessException → 422 Unprocessable Entity
     * - AggregateNotFoundException → 404 Not Found
     * - IllegalArgumentException → 400 Bad Request
     * - Exception → 500 Internal Server Error
     *
     * @param command The command to dispatch
     * @param <T>     The command type
     */
    @Override
    @Transactional
    public <T extends Command> void dispatch(T command) {
        log.info("Dispatching command: {}", command.getClass().getSimpleName());

        switch (command) {
            case BikeCommand bikeCommand -> dispatchBikeCommand(bikeCommand);
            default -> throw new UnsupportedOperationException(
                "No handler registered for command type: " + command.getClass().getName()
            );
        }

        log.info("Successfully handled command: {}", command.getClass().getSimpleName());
    }

    /**
     * Dispatch bike-specific commands.
     * This method provides exhaustive checking - if you add a new BikeCommand,
     * the compiler will force you to handle it here.
     *
     * @param command The bike command to dispatch
     */
    private void dispatchBikeCommand(BikeCommand command) {
        switch (command) {
            case RegisterBikeCommand cmd -> bikeHandler.handleRegisterBike(cmd);
            case MarkBikeForMaintenanceCommand cmd -> bikeHandler.handleMarkForMaintenance(cmd);
            case CompleteBikeMaintenanceCommand cmd -> bikeHandler.handleCompleteMaintenance(cmd);
            case RetireBikeCommand cmd -> bikeHandler.handleRetireBikeCommand(cmd);
        }
    }
}
