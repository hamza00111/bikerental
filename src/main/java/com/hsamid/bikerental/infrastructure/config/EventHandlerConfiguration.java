package com.hsamid.bikerental.infrastructure.config;

import com.hsamid.bikerental.command.bike.domain.BikeMarkedForMaintenanceEvent;
import com.hsamid.bikerental.command.bike.domain.BikeRegisteredEvent;
import com.hsamid.bikerental.infrastructure.eventbus.EventBus;
import com.hsamid.bikerental.query.bike.projections.BikeProjection;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration class to register event handlers (projections) with the event bus.
 * This wiring is done manually (no framework magic) as per the architecture requirements.
 */
@Configuration
public class EventHandlerConfiguration {
    private static final Logger log = LoggerFactory.getLogger(EventHandlerConfiguration.class);

    private final EventBus eventBus;
    private final BikeProjection bikeProjection;

    public EventHandlerConfiguration(
            EventBus eventBus,
            BikeProjection bikeProjection) {
        this.eventBus = eventBus;
        this.bikeProjection = bikeProjection;
    }

    /**
     * Register all event handlers (projections) after Spring context initialization.
     */
    @PostConstruct
    public void registerEventHandlers() {
        log.info("Registering event handlers...");

        // Register Bike event handlers
        eventBus.subscribe(BikeRegisteredEvent.class, bikeProjection);
        eventBus.subscribe(BikeMarkedForMaintenanceEvent.class, bikeProjection);

        // Future events will be registered here:
        // eventBus.subscribe(BikeMaintenanceCompletedEvent.class, bikeProjection);

        log.info("Event handlers registered successfully");
    }
}
