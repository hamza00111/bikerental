package com.hsamid.bikerental.bike.query.config;

import com.hsamid.bikerental.bike.command.domain.events.*;
import com.hsamid.bikerental.common.messaging.EventBus;
import com.hsamid.bikerental.bike.query.projections.BikeProjection;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration class to register bike event handlers with the bike-specific event bus.
 * Uses bike-context event bus for bounded context isolation.
 */
@Configuration
public class BikeEventHandlerConfiguration {
    private static final Logger log = LoggerFactory.getLogger(BikeEventHandlerConfiguration.class);

    private final EventBus bikeEventBus;
    private final BikeProjection bikeProjection;

    public BikeEventHandlerConfiguration(
            @Qualifier("bikeEventBus") EventBus bikeEventBus,
            BikeProjection bikeProjection) {
        this.bikeEventBus = bikeEventBus;
        this.bikeProjection = bikeProjection;
    }

    /**
     * Register all event handlers (projections) with bike-specific event bus.
     */
    @PostConstruct
    public void registerEventHandlers() {
        log.info("Registering Bike event handlers with bike event bus...");

        // Register Bike event handlers to bike-specific event bus
        bikeEventBus.subscribe(BikeRegisteredEvent.class, bikeProjection);
        bikeEventBus.subscribe(BikeLocationUpdatedEvent.class, bikeProjection);
        bikeEventBus.subscribe(BikeMarkedForMaintenanceEvent.class, bikeProjection);
        bikeEventBus.subscribe(BikeMaintenanceCompletedEvent.class, bikeProjection);
        bikeEventBus.subscribe(BikeRetiredEvent.class, bikeProjection);

        log.info("Bike event handlers registered successfully");
    }
}
