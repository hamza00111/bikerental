package com.hsamid.bikerental.bike.command.application;

import com.hsamid.bikerental.bike.command.domain.Bike;
import com.hsamid.bikerental.bike.command.domain.commands.*;
import com.hsamid.bikerental.bike.command.domain.exception.BikeAlreadyExistsException;
import com.hsamid.bikerental.common.application.CommandHandler;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.domain.exception.AggregateNotFoundException;
import com.hsamid.bikerental.common.logging.MessageLogger;
import com.hsamid.bikerental.common.messaging.EventBus;
import com.hsamid.bikerental.common.domain.EventStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BikeCommandHandler extends CommandHandler<String> {

    private static final Logger log = LoggerFactory.getLogger(BikeCommandHandler.class);

    public BikeCommandHandler(EventStore<String> eventStore, @Qualifier("bikeEventBus") EventBus eventBus) {
        super(eventStore, eventBus);
    }

    public void handleRegisterBike(RegisterBikeCommand command) {
        log.info("Handling RegisterBikeCommand for bike: {}", command.bikeId());
        List<DomainEvent> existingEvents = eventStore.getEventsForAggregate(command.bikeId());
        if (!existingEvents.isEmpty()) {
            throw new BikeAlreadyExistsException(command.bikeId());
        }

        // Log aggregate creation (Axon-style)
        MessageLogger.logAggregateCreation("Bike", command.bikeId());

        Bike bike = Bike.register(
                command.bikeId(),
                command.bikeType(),
                command.location(),
                command.model(),
                command.description(),
                command.pricePerHour(),
                command.pricePerDay(),
                command.imageUrl()
        );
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

    public void handleUpdateBikePricingCommand(UpdateBikePricingCommand command) {
        log.info("Handling UpdateBikePricingCommand for bike: {}", command.bikeId());
        Bike bike = loadBikeFromHistory(command.bikeId());
        bike.updatePricing(command.pricePerHour(), command.pricePerDay());
        persistAndPublishEvents(command.bikeId(), bike, bike.getVersion());
        log.info("Successfully updated bike pricing: {}", command.bikeId());
    }

    public void handleUpdateBikeDetailsCommand(UpdateBikeDetailsCommand command) {
        log.info("Handling UpdateBikeDetailsCommand for bike: {}", command.bikeId());
        Bike bike = loadBikeFromHistory(command.bikeId());
        bike.updateDetails(command.model(), command.description(), command.imageUrl());
        persistAndPublishEvents(command.bikeId(), bike, bike.getVersion());
        log.info("Successfully updated bike details: {}", command.bikeId());
    }

    private Bike loadBikeFromHistory(String bikeId) {
        if (bikeId == null) {
            throw new IllegalArgumentException("Invalid command parameters");
        }

        // Log aggregate loading (Axon-style)
        MessageLogger.logEventStoreQuery(bikeId);

        long queryStart = System.currentTimeMillis();
        List<DomainEvent> existingEvents = eventStore.getEventsForAggregate(bikeId);
        long queryDuration = System.currentTimeMillis() - queryStart;

        if (existingEvents.isEmpty()) {
            log.debug("No events found for aggregate [aggregateId={}]", bikeId);
            throw new AggregateNotFoundException("Bike", bikeId);
        }

        // Log query completion with timing
        MessageLogger.logEventStoreQueryComplete(bikeId, existingEvents.size(), queryDuration);

        // Log aggregate loading start
        MessageLogger.logAggregateLoading(bikeId, existingEvents.size());

        Bike bike = Bike.fromHistory(bikeId, existingEvents);

        // Log aggregate loaded successfully
        MessageLogger.logAggregateLoaded(bikeId, bike.getVersion());

        return bike;
    }

}
