package com.hsamid.bikerental.bike.command.application;

import com.hsamid.bikerental.bike.command.domain.Bike;
import com.hsamid.bikerental.bike.command.domain.commands.*;
import com.hsamid.bikerental.bike.command.domain.exception.BikeAlreadyExistsException;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.domain.exception.AggregateNotFoundException;
import com.hsamid.bikerental.common.messaging.EventBus;
import com.hsamid.bikerental.common.domain.EventStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BikeCommandHandler {
    private static final Logger log = LoggerFactory.getLogger(BikeCommandHandler.class);

    private final EventStore eventStore;
    private final EventBus eventBus;

    public BikeCommandHandler(EventStore eventStore, EventBus eventBus) {
        this.eventStore = eventStore;
        this.eventBus = eventBus;
    }

    public void handleRegisterBike(RegisterBikeCommand command) {
        if (command.bikeId() == null || command.bikeType() == null) {
            throw new IllegalArgumentException("Invalid command parameters");
        }
        log.info("Handling RegisterBikeCommand for bike: {}", command.bikeId());
        List<DomainEvent> existingEvents = eventStore.getEventsForAggregate(command.bikeId());
        if (!existingEvents.isEmpty()) {
            throw new BikeAlreadyExistsException(command.bikeId());
        }
        Bike bike = Bike.register(command.bikeId(), command.bikeType(), command.location());
        persistAndPublishEvents(command.bikeId(), bike, -1);

        log.info("Successfully registered bike: {}", command.bikeId());
    }

    public void handleUpdateBikeLocation(UpdateBikeLocationCommand command) {
        if (command.bikeId() == null) {
            throw new IllegalArgumentException("Bike ID cannot be null");
        }
        log.info("Handling UpdateBikeLocationCommand for bike: {}", command.bikeId());
        Bike bike = loadBikeFromHistory(command.bikeId());
        bike.updateLocation(command.longitude(), command.latitude());
        persistAndPublishEvents(command.bikeId(), bike, bike.getVersion());
        log.info("Successfully updated bike location: {}", command.bikeId());
    }

    public void handleMarkForMaintenance(MarkBikeForMaintenanceCommand command) {
        log.info("Handling MarkBikeForMaintenanceCommand for bike: {}", command.bikeId());
        Bike bike = loadBikeFromHistory(command.bikeId());
        bike.markAsMaintenanceStarted();
        persistAndPublishEvents(command.bikeId(), bike, bike.getVersion());
        log.info("Successfully marked bike for maintenance: {}", command.bikeId());
    }

    public void handleCompleteMaintenance(CompleteBikeMaintenanceCommand command) {
        log.info("Handling CompleteBikeMaintenanceCommand for bike: {}", command.bikeId());
        Bike bike = loadBikeFromHistory(command.bikeId());
        bike.completeMaintenance();
        persistAndPublishEvents(command.bikeId(), bike, bike.getVersion());
        log.info("Successfully completed bike maintenance: {}", command.bikeId());
    }

    public void handleRetireBikeCommand(RetireBikeCommand command) {
        log.info("Handling RetireBikeCommand for bike: {}", command.bikeId());
        Bike bike = loadBikeFromHistory(command.bikeId());
        bike.retire();
        persistAndPublishEvents(command.bikeId(), bike, bike.getVersion());
        log.info("Successfully retired bike: {}", command.bikeId());
    }

    private Bike loadBikeFromHistory(String bikeId) {
        if (bikeId == null) {
            throw new IllegalArgumentException("Invalid command parameters");
        }

        List<DomainEvent> existingEvents = eventStore.getEventsForAggregate(bikeId);
        if (existingEvents.isEmpty()) {
            throw new AggregateNotFoundException("Bike", bikeId);
        }

        return Bike.fromHistory(bikeId, existingEvents);
    }

    private void persistAndPublishEvents(String aggregateId, Bike bike, long expectedVersion) {
        List<DomainEvent> events = bike.getUncommittedEvents();
        log.info("Generated {} events", events.size());

        eventStore.saveEvents(aggregateId, events, expectedVersion);
        log.info("Saved events to event store");

        events.forEach(event -> {
            log.debug("Publishing event: {}", event.getEventType());
            eventBus.publish(event);
        });
        log.info("Published events to event bus");

        bike.markEventsAsCommitted();
    }

}
