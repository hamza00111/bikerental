package com.hsamid.bikerental.bike.command.application;

import com.hsamid.bikerental.bike.command.domain.commands.*;
import com.hsamid.bikerental.common.application.CommandBus;
import com.hsamid.bikerental.common.application.LoggingCommandInterceptor;
import com.hsamid.bikerental.common.domain.Command;
import com.hsamid.bikerental.common.messaging.EventContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * CommandBus implementation using Java 21 pattern matching with sealed types.
 * Includes Axon Framework-style interceptor for lifecycle logging and performance tracking.
 */
@Component("simpleBikeCommandBus")
@Slf4j
public class SimpleBikeCommandBus implements CommandBus {

    private final BikeCommandHandler bikeHandler;
    private final LoggingCommandInterceptor loggingInterceptor;

    public SimpleBikeCommandBus(BikeCommandHandler bikeHandler,
                                LoggingCommandInterceptor loggingInterceptor) {
        this.bikeHandler = bikeHandler;
        this.loggingInterceptor = loggingInterceptor;
        log.info("Initialized PatternMatchingCommandBus with sealed type checking and logging interceptor");
    }

    /**
     * Dispatch a command to its handler using pattern matching.
     * Includes interceptor hooks for logging and performance tracking.
     *
     * @param command The command to dispatch
     * @param <T>     The command type
     */
    @Override
    @Transactional
    public <T extends Command> void dispatch(T command) {
        long startTime = System.currentTimeMillis();

        try {
            // Step 1: Validate and set context (correlationId, aggregateId, causationId)
            validateAndEnrichEventContextWithTracingContext(command);

            // Step 2: Log command reception (Axon-style interceptor)
            loggingInterceptor.onCommandReceived(command);

            // Step 3: Dispatch to handler
            if (command instanceof BikeCommand bikeCommand) {
                dispatchBikeCommand(bikeCommand);
            } else {
                throw new UnsupportedOperationException(
                        "No handler registered for command type: " + command.getClass().getName()
                );
            }

            // Step 4: Log successful handling with timing
            long executionTime = System.currentTimeMillis() - startTime;
            loggingInterceptor.onCommandHandled(command, executionTime);

        } catch (Exception e) {
            long executionTime = System.currentTimeMillis() - startTime;
            loggingInterceptor.onCommandFailed(command, e, executionTime);
            throw e;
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
            case UpdateBikePricingCommand cmd -> bikeHandler.handleUpdateBikePricingCommand(cmd);
            case UpdateBikeDetailsCommand cmd -> bikeHandler.handleUpdateBikeDetailsCommand(cmd);
        }
    }
}
