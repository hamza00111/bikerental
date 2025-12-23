package com.hsamid.bikerental.command.bike.application;

import com.hsamid.bikerental.command.bike.domain.Bike;
import com.hsamid.bikerental.command.bike.domain.MarkBikeForMaintenanceCommand;
import com.hsamid.bikerental.command.bike.domain.RegisterBikeCommand;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.infrastructure.eventbus.EventBus;
import com.hsamid.bikerental.infrastructure.eventstore.EventStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Command handler for Bike aggregate commands.
 * Implements the event sourcing flow:
 * 1. Load aggregate from event history (or create new)
 * 2. Execute business logic (generates events)
 * 3. Save events to event store
 * 4. Publish events to event bus for projections
 */
@Component
public class BikeCommandHandler {
    private static final Logger log = LoggerFactory.getLogger(BikeCommandHandler.class);

    private final EventStore eventStore;
    private final EventBus eventBus;

    public BikeCommandHandler(EventStore eventStore, EventBus eventBus) {
        this.eventStore = eventStore;
        this.eventBus = eventBus;
    }

    /**
     * Handle RegisterBikeCommand.
     * This is the EVENT SOURCING flow in action!
     *
     * @param command The command to register a new bike
     */
    public void handleRegisterBike(RegisterBikeCommand command) {
        log.info("Handling RegisterBikeCommand for bike: {}", command.bikeId());

        // Validate command
        if (command.bikeId() == null || command.bikeType() == null) {
            throw new IllegalArgumentException("Invalid command parameters");
        }

        // Check if bike already exists by checking for events
        List<DomainEvent> existingEvents = eventStore.getEventsForAggregate(command.bikeId());
        if (!existingEvents.isEmpty()) {
            throw new IllegalStateException("Bike already exists: " + command.bikeId());
        }

        // Create new aggregate - this generates BikeRegisteredEvent internally
        Bike bike = new Bike(
            command.bikeId(),
            command.bikeType(),
            command.location()
        );

        // Get uncommitted events from aggregate
        List<DomainEvent> events = bike.getUncommittedEvents();

        log.info("Generated {} events for bike registration", events.size());

        // EVENT SOURCING: Save events to event store (NOT aggregate state!)
        // -1 means we expect this to be a new aggregate
        eventStore.saveEvents(command.bikeId(), events, -1);

        log.info("Saved events to event store");

        // Publish events to event bus so projections can update read models
        events.forEach(event -> {
            log.debug("Publishing event: {}", event.getEventType());
            eventBus.publish(event);
        });

        log.info("Published events to event bus");

        // Mark events as committed in aggregate
        bike.markEventsAsCommitted();

        log.info("Successfully registered bike: {}", command.bikeId());
    }

    public void handleMarkForMaintenance(MarkBikeForMaintenanceCommand command) {
        if (command.bikeId() == null) {
            log.error("Invalid command parameters: bikeId is null");
            throw new IllegalArgumentException("Invalid command parameters");
        }

        log.info("Handling MarkBikeForMaintenanceCommand for bike: {}", command.bikeId());
        List<DomainEvent> existingEvents = eventStore.getEventsForAggregate(command.bikeId());
        if (existingEvents.isEmpty()) {
            log.error("Bike does not exist: {}", command.bikeId());
            throw new IllegalStateException("Bike does not exist: " + command.bikeId());
        }

        Bike bike = new Bike();
        bike.loadFromHistory(existingEvents);

        log.info("Marking bike for maintenance...");
        bike.markAsMaintenanceStarted();
        log.info("Bike marked for maintenance successfully");

        bike.getUncommittedEvents().forEach(event -> {
            log.debug("Publishing event {} {}", event.getEventType(), event.getAggregateId());
            eventBus.publish(event);
        });

        log.info("Published events to event bus");
        bike.markEventsAsCommitted();

        log.info("Successfully marked bike for maintenance: {}", command.bikeId());
    }
}
