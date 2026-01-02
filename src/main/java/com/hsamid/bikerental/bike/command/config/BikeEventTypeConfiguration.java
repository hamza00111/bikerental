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

    @PostConstruct
    public void registerBikeEvents() {
        log.info("Registering bike event types...");

        // Register logical event type mappings
        EventTypeRegistry.register("bike.registered.v1", BikeRegisteredEvent.class);
        EventTypeRegistry.register("bike.location_updated.v1", BikeLocationUpdatedEvent.class);
        EventTypeRegistry.register("bike.marked_for_maintenance.v1", BikeMarkedForMaintenanceEvent.class);
        EventTypeRegistry.register("bike.maintenance_completed.v1", BikeMaintenanceCompletedEvent.class);
        EventTypeRegistry.register("bike.retired.v1", BikeRetiredEvent.class);

        // Register legacy FQCN mappings for backward compatibility with existing events
        EventTypeRegistry.registerLegacy("com.hsamid.bikerental.bike.command.domain.events.BikeRegisteredEvent", BikeRegisteredEvent.class);
        EventTypeRegistry.registerLegacy("com.hsamid.bikerental.bike.command.domain.events.BikeLocationUpdatedEvent", BikeLocationUpdatedEvent.class);
        EventTypeRegistry.registerLegacy("com.hsamid.bikerental.bike.command.domain.events.BikeMarkedForMaintenanceEvent", BikeMarkedForMaintenanceEvent.class);
        EventTypeRegistry.registerLegacy("com.hsamid.bikerental.bike.command.domain.events.BikeMaintenanceCompletedEvent", BikeMaintenanceCompletedEvent.class);
        EventTypeRegistry.registerLegacy("com.hsamid.bikerental.bike.command.domain.events.BikeRetiredEvent", BikeRetiredEvent.class);

        log.info("Bike event types registered successfully");
    }
}
