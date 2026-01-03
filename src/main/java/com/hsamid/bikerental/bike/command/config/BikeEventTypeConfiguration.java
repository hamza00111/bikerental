package com.hsamid.bikerental.bike.command.config;

import com.hsamid.bikerental.bike.command.domain.events.BikeLocationUpdatedEvent;
import com.hsamid.bikerental.bike.command.domain.events.BikeMaintenanceCompletedEvent;
import com.hsamid.bikerental.bike.command.domain.events.BikeMarkedForMaintenanceEvent;
import com.hsamid.bikerental.bike.command.domain.events.BikeRegisteredEvent;
import com.hsamid.bikerental.bike.command.domain.events.BikeRetiredEvent;
import com.hsamid.bikerental.common.domain.EventTypeRegistry;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;

/**
 * Registers all bike event types with the EventTypeRegistry at application startup.
 *
 * This configuration ensures bike events can be:
 * - Serialized with logical names (not FQCNs)
 * - Deserialized even after package refactoring
 * - Migrated to separate microservices
 */
@Configuration
public class BikeEventTypeConfiguration {

    private static final Logger log = LoggerFactory.getLogger(BikeEventTypeConfiguration.class);

    private final EventTypeRegistry eventTypeRegistry;

    public BikeEventTypeConfiguration(EventTypeRegistry eventTypeRegistry) {
        this.eventTypeRegistry = eventTypeRegistry;
    }

    @PostConstruct
    public void registerBikeEvents() {
        log.info("Registering bike event types...");

        // Register logical event type mappings
        eventTypeRegistry.register("bike.registered.v1", BikeRegisteredEvent.class);
        eventTypeRegistry.register("bike.location_updated.v1", BikeLocationUpdatedEvent.class);
        eventTypeRegistry.register("bike.marked_for_maintenance.v1", BikeMarkedForMaintenanceEvent.class);
        eventTypeRegistry.register("bike.maintenance_completed.v1", BikeMaintenanceCompletedEvent.class);
        eventTypeRegistry.register("bike.retired.v1", BikeRetiredEvent.class);

        // Register legacy FQCN mappings for backward compatibility with existing events
        eventTypeRegistry.registerLegacy("com.hsamid.bikerental.bike.command.domain.events.BikeRegisteredEvent", BikeRegisteredEvent.class);
        eventTypeRegistry.registerLegacy("com.hsamid.bikerental.bike.command.domain.events.BikeLocationUpdatedEvent", BikeLocationUpdatedEvent.class);
        eventTypeRegistry.registerLegacy("com.hsamid.bikerental.bike.command.domain.events.BikeMarkedForMaintenanceEvent", BikeMarkedForMaintenanceEvent.class);
        eventTypeRegistry.registerLegacy("com.hsamid.bikerental.bike.command.domain.events.BikeMaintenanceCompletedEvent", BikeMaintenanceCompletedEvent.class);
        eventTypeRegistry.registerLegacy("com.hsamid.bikerental.bike.command.domain.events.BikeRetiredEvent", BikeRetiredEvent.class);

        log.info("Bike event types registered successfully");
    }
}
