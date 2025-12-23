package com.hsamid.bikerental.api.rest;

import com.hsamid.bikerental.command.bike.domain.MarkBikeForMaintenanceCommand;
import com.hsamid.bikerental.command.bike.domain.RegisterBikeCommand;
import com.hsamid.bikerental.common.valueobjects.BikeType;
import com.hsamid.bikerental.common.valueobjects.Location;
import com.hsamid.bikerental.infrastructure.commandbus.CommandBus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for bike commands (write operations).
 * Follows CQRS pattern - only handles commands, not queries.
 */
@RestController
@RequestMapping("/api/bikes")
public class BikeCommandController {
    private static final Logger log = LoggerFactory.getLogger(BikeCommandController.class);

    private final CommandBus commandBus;

    public BikeCommandController(CommandBus commandBus) {
        this.commandBus = commandBus;
    }

    /**
     * Register a new bike in the system.
     * POST /api/bikes
     */
    @PostMapping
    public ResponseEntity<BikeResponse> registerBike(@RequestBody RegisterBikeRequest request) {
        log.info("Received request to register bike of type: {}", request.bikeType());

        // Generate unique bike ID
        String bikeId = "bike-" + UUID.randomUUID();

        // Create and dispatch command
        RegisterBikeCommand command = new RegisterBikeCommand(
            bikeId,
            request.bikeType(),
            new Location(request.latitude(), request.longitude())
        );

        // Dispatch command through the command bus
        // This will trigger the event sourcing flow
        commandBus.dispatch(command);

        log.info("Successfully registered bike with ID: {}", bikeId);

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(new BikeResponse(bikeId, "Bike registered successfully"));
    }

    @PutMapping("api/bikes/{id}/maintenance")
    public ResponseEntity<BikeResponse> markBikeForMaintenance(@PathVariable String id) {
        log.info("Received request to mark bike of id {} for maintenance", id);

        MarkBikeForMaintenanceCommand command = new MarkBikeForMaintenanceCommand(id);

        commandBus.dispatch(command);

        log.info("Successfully marked bike for maintenance: {}", id);

        return ResponseEntity.ok(new BikeResponse(id, "Bike marked for maintenance successfully"));
    }

    /**
     * Request DTO for registering a bike.
     */
    public record RegisterBikeRequest(
        BikeType bikeType,
        double latitude,
        double longitude
    ) {}

    /**
     * Response DTO for bike operations.
     */
    public record BikeResponse(
        String bikeId,
        String message
    ) {}
}
