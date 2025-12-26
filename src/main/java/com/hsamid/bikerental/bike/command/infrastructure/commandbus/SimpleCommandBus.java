package com.hsamid.bikerental.bike.command.infrastructure.commandbus;

import com.hsamid.bikerental.bike.command.application.BikeCommandHandler;
import com.hsamid.bikerental.bike.command.application.CommandBus;
import com.hsamid.bikerental.bike.command.domain.commands.*;
import com.hsamid.bikerental.common.domain.Command;
import com.hsamid.bikerental.common.messaging.EventContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * CommandBus implementation using Java 21 pattern matching with sealed types.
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
     * @param command The command to dispatch
     * @param <T>     The command type
     */
    @Override
    @Transactional
    public <T extends Command> void dispatch(T command) {
        try {
            String correlationId = command.getCorrelationId();
            if (correlationId == null) {
                throw new IllegalArgumentException(
                        "Command must have a correlationId. " +
                        "REST controllers should extract from X-Correlation-ID header or generate. " +
                        "Event handlers should use the causing event's correlationId."
                );
            }
            command.validate();
            EventContext.setCorrelationId(correlationId);

            String causationId = command.getCausationId();
            EventContext.setCausationId(causationId);  // null is okay

            log.info("Dispatching command: {} [correlationId={}, causationId={}]",
                    command.getClass().getSimpleName(),
                    correlationId,
                    causationId != null ? causationId : "none");

            if (command instanceof BikeCommand bikeCommand) {
                dispatchBikeCommand(bikeCommand);
            } else {
                throw new UnsupportedOperationException(
                        "No handler registered for command type: " + command.getClass().getName()
                );
            }

            log.info("Successfully handled command: {} [correlationId={}, causationId={}]",
                    command.getClass().getSimpleName(),
                    correlationId,
                    causationId != null ? causationId : "none");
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
