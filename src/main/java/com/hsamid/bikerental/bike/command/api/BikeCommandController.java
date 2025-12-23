package com.hsamid.bikerental.bike.command.api;

import com.hsamid.bikerental.bike.command.domain.commands.CompleteBikeMaintenanceCommand;
import com.hsamid.bikerental.bike.command.domain.commands.MarkBikeForMaintenanceCommand;
import com.hsamid.bikerental.bike.command.domain.commands.RegisterBikeCommand;
import com.hsamid.bikerental.bike.command.domain.commands.RetireBikeCommand;
import com.hsamid.bikerental.common.valueobjects.BikeType;
import com.hsamid.bikerental.common.valueobjects.Location;
import com.hsamid.bikerental.bike.command.infrastructure.commandbus.CommandBus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for bike commands (write operations).
 * Follows CQRS pattern - only handles commands, not queries.
 *
 * Uses Bean Validation (@Valid, @NotNull, etc.) to validate requests.
 * Validation errors are handled by GlobalExceptionHandler and return 400 Bad Request.
 */
@RestController
@RequestMapping("/api/bikes")
@Validated
public class BikeCommandController {
    private static final Logger log = LoggerFactory.getLogger(BikeCommandController.class);

    private final CommandBus commandBus;

    public BikeCommandController(CommandBus commandBus) {
        this.commandBus = commandBus;
    }

    /**
     * Register a new bike in the system.
     * POST /api/bikes
     *
     * @param request Validated request with bike details
     * @return 201 Created with bike ID
     */
    @PostMapping
    public ResponseEntity<BikeResponse> registerBike(@Valid @RequestBody RegisterBikeRequest request) {
        log.info("Received request to register bike of type: {}", request.bikeType());

        String bikeId = request.bikeId();

        RegisterBikeCommand command = new RegisterBikeCommand(
                request.bikeId(),
                request.bikeType(),
                new Location(request.latitude(), request.longitude())
        );

        commandBus.dispatch(command);

        log.info("Successfully registered bike with ID: {}", bikeId);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new BikeResponse(bikeId, "Bike registered successfully"));
    }

    /**
     * Mark a bike for maintenance.
     * PUT /api/bikes/{id}/maintenance
     *
     * @param id Bike ID (must not be blank)
     * @return 200 OK
     */
    @PutMapping("/{id}/maintenance")
    public ResponseEntity<BikeResponse> markBikeForMaintenance(
            @PathVariable @NotBlank(message = "Bike ID must not be blank") String id) {
        log.info("Received request to mark bike of id {} for maintenance", id);

        MarkBikeForMaintenanceCommand command = new MarkBikeForMaintenanceCommand(id);

        commandBus.dispatch(command);

        log.info("Successfully marked bike for maintenance: {}", id);

        return ResponseEntity.ok(new BikeResponse(id, "Bike marked for maintenance successfully"));
    }

    /**
     * Complete maintenance on a bike.
     * PUT /api/bikes/{id}/complete-maintenance
     *
     * @param id Bike ID (must not be blank)
     * @return 200 OK
     */
    @PutMapping("/{id}/complete-maintenance")
    public ResponseEntity<BikeResponse> completeMaintenance(
            @PathVariable @NotBlank(message = "Bike ID must not be blank") String id) {
        log.info("Received request to complete maintenance for bike of id {}", id);

        CompleteBikeMaintenanceCommand command = new CompleteBikeMaintenanceCommand(id);

        commandBus.dispatch(command);

        log.info("Successfully completed maintenance for bike: {}", id);

        return ResponseEntity.ok(new BikeResponse(id, "Bike completed maintenance successfully"));
    }

    /**
     * Retire a bike from service.
     * DELETE /api/bikes/{id}/retire
     *
     * @param id Bike ID (must not be blank)
     * @return 200 OK
     */
    @DeleteMapping("/{id}/retire")
    public ResponseEntity<BikeResponse> retireBike(
            @PathVariable @NotBlank(message = "Bike ID must not be blank") String id) {
        log.info("Received request to retire bike of id {}", id);
        RetireBikeCommand command = new RetireBikeCommand(id);
        commandBus.dispatch(command);
        return ResponseEntity.ok(new BikeResponse(id, "Bike retired successfully"));
    }

    /**
     * Request DTO for registering a bike.
     * All fields are validated using Bean Validation annotations.
     */
    public record RegisterBikeRequest(
            @NotBlank(message = "Bike ID must not be blank")
            String bikeId,

            @NotNull(message = "Bike type must not be null")
            BikeType bikeType,

            @Min(value = -90, message = "Latitude must be at least -90")
            @Max(value = 90, message = "Latitude must be at most 90")
            double latitude,

            @Min(value = -180, message = "Longitude must be at least -180")
            @Max(value = 180, message = "Longitude must be at most 180")
            double longitude
    ) {
    }

    /**
     * Response DTO for bike operations.
     */
    public record BikeResponse(
            String bikeId,
            String message
    ) {
    }
}
