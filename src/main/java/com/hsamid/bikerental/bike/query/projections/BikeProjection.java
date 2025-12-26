package com.hsamid.bikerental.bike.query.projections;

import com.hsamid.bikerental.bike.command.domain.events.*;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.valueobjects.BikeStatus;
import com.hsamid.bikerental.common.messaging.EventHandler;
import com.hsamid.bikerental.bike.query.readmodel.BikeReadModel;
import com.hsamid.bikerental.bike.query.readmodel.BikeReadRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Projection that updates the Bike read model in response to domain events.
 * This is the QUERY SIDE of CQRS.
 * <p>
 * Key points:
 * - Listens to events from the event bus
 * - Updates denormalized read models for efficient querying
 * - Separate transaction from command side
 * - Eventually consistent with the event store
 */
@Component
public class BikeProjection implements EventHandler {
    private static final Logger log = LoggerFactory.getLogger(BikeProjection.class);

    private final BikeReadRepository readRepository;

    public BikeProjection(BikeReadRepository readRepository) {
        this.readRepository = readRepository;
    }

    /**
     * Handle domain events and route to specific handlers.
     */
    @Override
    @Transactional
    public void handle(DomainEvent event) {
        switch (event) {
            case BikeRegisteredEvent e -> on(e);
            case BikeMarkedForMaintenanceEvent e -> on(e);
            case BikeMaintenanceCompletedEvent e -> on(e);
            case BikeRetiredEvent e -> on(e);
            case BikeLocationUpdatedEvent e -> on(e);
            default -> log.debug("Unhandled event type in BikeProjection: {}", event.getEventType());
        }
    }

    /**
     * Handle BikeRegisteredEvent by creating a new read model entry.
     */
    public void on(BikeRegisteredEvent event) {
        log.info("Projecting BikeRegisteredEvent for bike: {}", event.getBikeId());

        BikeReadModel readModel = BikeReadModel.builder()
                .bikeId(event.getBikeId())
                .bikeType(event.getBikeType())
                .latitude(event.getLocation().latitude())
                .longitude(event.getLocation().longitude())
                .status(BikeStatus.AVAILABLE)
                .totalRentals(0)
                .build();

        readRepository.save(readModel);

        log.info("Successfully created read model for bike: {}", event.getBikeId());
    }

    public void on(BikeLocationUpdatedEvent event) {
        log.info("Projecting BikeLocationUpdatedEvent for bike: {}", event.getBikeId());

        BikeReadModel readModel = readRepository.findById(event.getBikeId())
                .orElseThrow(() -> new IllegalStateException("Bike not found: " + event.getBikeId()));

        readModel.setLatitude(event.getLatitude());
        readModel.setLongitude(event.getLongitude());

        readRepository.save(readModel);

        log.info("Successfully updated location for bike: {}", event.getBikeId());
    }

    /**
     * Handle BikeMarkedForMaintenanceEvent by updating bike status.
     */
    public void on(BikeMarkedForMaintenanceEvent event) {
        log.info("Projecting BikeMarkedForMaintenanceEvent for bike: {}", event.getBikeId());

        BikeReadModel readModel = readRepository.findById(event.getBikeId())
                .orElseThrow(() -> new IllegalStateException("Bike not found: " + event.getBikeId()));

        readModel.setStatus(BikeStatus.MAINTENANCE);
        readRepository.save(readModel);

        log.info("Successfully updated bike status to MAINTENANCE for bike: {}", event.getBikeId());
    }

    public void on(BikeMaintenanceCompletedEvent event) {
        log.info("Projecting BikeMaintenanceCompletedEvent for bike: {}", event.getBikeId());

        BikeReadModel readModel = readRepository.findById(event.getBikeId())
                .orElseThrow(() -> new IllegalStateException("Bike not found: " + event.getBikeId()));

        readModel.setStatus(BikeStatus.AVAILABLE);
        readRepository.save(readModel);

        log.info("Successfully updated bike status to AVAILABLE for bike: {}", event.getBikeId());
    }

    public void on(BikeRetiredEvent event) {
        log.info("Projecting BikeRetiredEvent for bike: {}", event.getBikeId());
        BikeReadModel readModel = readRepository.findById(event.getBikeId())
                .orElseThrow(() -> new IllegalStateException("Bike not found: " + event.getBikeId()));
        readModel.setStatus(BikeStatus.RETIRED);
        readRepository.save(readModel);
        log.info("Successfully updated bike status to RETIRED for bike: {}", event.getBikeId());
    }
}
