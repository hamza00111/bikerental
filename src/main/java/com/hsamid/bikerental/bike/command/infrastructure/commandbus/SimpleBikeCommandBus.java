package com.hsamid.bikerental.bike.command.infrastructure.commandbus;

import com.hsamid.bikerental.bike.command.application.BikeCommandHandler;
import com.hsamid.bikerental.bike.command.domain.commands.*;
import com.hsamid.bikerental.common.application.CommandBus;
import com.hsamid.bikerental.common.domain.Command;
import com.hsamid.bikerental.common.messaging.EventContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * CommandBus implementation using Java 21 pattern matching with sealed types.
 */
@Component("simpleBikeCommandBus")
@Slf4j
public class SimpleBikeCommandBus implements CommandBus {

    private final BikeCommandHandler bikeHandler;

    public SimpleBikeCommandBus(BikeCommandHandler bikeHandler) {
        this.bikeHandler = bikeHandler;
        log.info("Initialized PatternMatchingCommandBus with sealed type checking");
    }

    /**
     * Dispatch a command to its handler using pattern matching.
     * @param command The command to dispatch
     * @param <T>     The command type
     */
    @Override
    @Transactional
    public <T extends Command> void dispatch(T command) {
        try {
            validateAndEnrichEventContextWithTracingContext(command);

            if (command instanceof BikeCommand bikeCommand) {
                dispatchBikeCommand(bikeCommand);
            } else {
                throw new UnsupportedOperationException(
                        "No handler registered for command type: " + command.getClass().getName()
                );
            }

            log.info("Successfully handled command: {} [correlationId={}, causationId={}]",
                    command.getClass().getSimpleName(),
                    command.getCorrelationId(),
                    command.getCausationId() != null ? command.getCausationId() : "none");
        } finally {
            EventContext.clear();
        }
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
            case UpdateBikeLocationCommand cmd -> bikeHandler.handleUpdateBikeLocation(cmd);
        }
    }
}
