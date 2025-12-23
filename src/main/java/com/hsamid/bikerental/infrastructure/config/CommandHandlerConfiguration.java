package com.hsamid.bikerental.infrastructure.config;

import com.hsamid.bikerental.command.bike.application.BikeCommandHandler;
import com.hsamid.bikerental.command.bike.domain.MarkBikeForMaintenanceCommand;
import com.hsamid.bikerental.command.bike.domain.RegisterBikeCommand;
import com.hsamid.bikerental.infrastructure.commandbus.CommandBus;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration class to register command handlers with the command bus.
 * This wiring is done manually (no framework magic) as per the architecture requirements.
 */
@Configuration
public class CommandHandlerConfiguration {
    private static final Logger log = LoggerFactory.getLogger(CommandHandlerConfiguration.class);

    private final CommandBus commandBus;
    private final BikeCommandHandler bikeCommandHandler;

    public CommandHandlerConfiguration(
            CommandBus commandBus,
            BikeCommandHandler bikeCommandHandler) {
        this.commandBus = commandBus;
        this.bikeCommandHandler = bikeCommandHandler;
    }

    /**
     * Register all command handlers after Spring context initialization.
     */
    @PostConstruct
    public void registerCommandHandlers() {
        log.info("Registering command handlers...");

        // Register Bike commands
        commandBus.register(RegisterBikeCommand.class, bikeCommandHandler::handleRegisterBike);
        commandBus.register(MarkBikeForMaintenanceCommand.class, bikeCommandHandler::handleMarkForMaintenance);

        // Future commands will be registered here:
        // commandBus.register(MarkBikeForMaintenanceCommand.class, bikeCommandHandler::handleMarkForMaintenance);
        // commandBus.register(CompleteBikeMaintenanceCommand.class, bikeCommandHandler::handleCompleteMaintenance);

        log.info("Command handlers registered successfully");
    }
}
