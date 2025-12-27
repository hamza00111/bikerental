package com.hsamid.bikerental.bike.command.api;

import com.hsamid.bikerental.common.application.CommandBus;
import com.hsamid.bikerental.bike.command.domain.commands.*;
import com.hsamid.bikerental.common.valueobjects.bike.BikeType;
import com.hsamid.bikerental.common.valueobjects.bike.Location;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for bike commands (write operations).
 */
@RestController
@RequestMapping("/api/bikes")
@Validated
public class BikeCommandController {
    private static final Logger log = LoggerFactory.getLogger(BikeCommandController.class);

    // Media type constants for versioning
    public static final String MEDIA_TYPE_V1 = "application/vnd.bikerental.bike-v1+json";

    private final CommandBus commandBus;

    public BikeCommandController(@Qualifier("simpleBikeCommandBus") CommandBus commandBus) {
        this.commandBus = commandBus;
    }

    /**
     * Register a new bike in the system.
     * POST /api/bikes
     * Version: 1 (Accept: application/vnd.bikerental.bike-v1+json)
     *
     * @param correlationId Correlation ID from HTTP header (optional, will be generated if not provided)
     * @param request Validated request with bike details
     * @return 201 Created with bike ID
     */
    @PostMapping(consumes = MEDIA_TYPE_V1, produces = MEDIA_TYPE_V1)
    public ResponseEntity<BikeResponse> registerBike(
            @RequestHeader(value = "X-Correlation-ID", required = false) String correlationId,
            @Valid @RequestBody RegisterBikeRequest request) {

        if (correlationId == null) {
            correlationId = UUID.randomUUID().toString();
        }

        log.info("Received request to register bike of type: {} [correlationId={}]",
                request.bikeType(), correlationId);

        String bikeId = request.bikeId();

        RegisterBikeCommand command = new RegisterBikeCommand(
                request.bikeId(),
                request.bikeType(),
                new Location(request.latitude(), request.longitude()),
                correlationId,
                null
        );

        commandBus.dispatch(command);

        log.info("Successfully registered bike with ID: {} [correlationId={}]", bikeId, correlationId);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new BikeResponse(bikeId, "Bike registered successfully"));
    }



    /**
     * Update bike location.
     * PUT /api/bikes/{id}/location
     * Version: 1 (Accept: application/vnd.bikerental.bike-v1+json)
     */
    @PutMapping(value = "/{id}/location", produces = MEDIA_TYPE_V1)
    public ResponseEntity<BikeResponse> updateBikeLocation(
            @PathVariable("id") String bikeId,
            @RequestParam("lon") double longitude,
            @RequestParam("lat") double latitude,
            @RequestHeader(value = "X-Correlation-ID", required = false) String correlationId
    ) {
        if (correlationId == null) {
            correlationId = UUID.randomUUID().toString();
        }

        UpdateBikeLocationCommand command = new UpdateBikeLocationCommand(
                bikeId,
                longitude,
                latitude,
                correlationId,
                null);

        commandBus.dispatch(command);
        return ResponseEntity.ok(new BikeResponse(bikeId, "Bike location updated successfully"));
    }

    /**
     * Mark a bike for maintenance.
     * PUT /api/bikes/{id}/maintenance
     * Version: 1 (Accept: application/vnd.bikerental.bike-v1+json)
     *
     * @param correlationId Correlation ID from HTTP header (optional, will be generated if not provided)
     * @param id Bike ID (must not be blank)
     * @return 200 OK
     */
    @PutMapping(value = "/{id}/maintenance", produces = MEDIA_TYPE_V1)
    public ResponseEntity<BikeResponse> markBikeForMaintenance(
            @RequestHeader(value = "X-Correlation-ID", required = false) String correlationId,
            @PathVariable @NotBlank(message = "Bike ID must not be blank") String id) {

        if (correlationId == null) {
            correlationId = UUID.randomUUID().toString();
        }

        log.info("Received request to mark bike of id {} for maintenance [correlationId={}]",
                id, correlationId);

        MarkBikeForMaintenanceCommand command = new MarkBikeForMaintenanceCommand(
                id,
                correlationId,
                null
        );

        commandBus.dispatch(command);

        log.info("Successfully marked bike for maintenance: {} [correlationId={}]", id, correlationId);

        return ResponseEntity.ok(new BikeResponse(id, "Bike marked for maintenance successfully"));
    }

    /**
     * Complete maintenance on a bike.
     * PUT /api/bikes/{id}/complete-maintenance
     * Version: 1 (Accept: application/vnd.bikerental.bike-v1+json)
     *
     * @param correlationId Correlation ID from HTTP header (optional, will be generated if not provided)
     * @param id Bike ID (must not be blank)
     * @return 200 OK
     */
    @PutMapping(value = "/{id}/complete-maintenance", produces = MEDIA_TYPE_V1)
    public ResponseEntity<BikeResponse> completeMaintenance(
            @RequestHeader(value = "X-Correlation-ID", required = false) String correlationId,
            @PathVariable @NotBlank(message = "Bike ID must not be blank") String id) {

        if (correlationId == null) {
            correlationId = UUID.randomUUID().toString();
        }

        log.info("Received request to complete maintenance for bike of id {} [correlationId={}]",
                id, correlationId);

        CompleteBikeMaintenanceCommand command = new CompleteBikeMaintenanceCommand(
                id,
                correlationId,
                null
        );

        commandBus.dispatch(command);

        log.info("Successfully completed maintenance for bike: {} [correlationId={}]", id, correlationId);

        return ResponseEntity.ok(new BikeResponse(id, "Bike completed maintenance successfully"));
    }

    /**
     * Retire a bike from service.
     * DELETE /api/bikes/{id}/retire
     * Version: 1 (Accept: application/vnd.bikerental.bike-v1+json)
     *
     * @param correlationId Correlation ID from HTTP header (optional, will be generated if not provided)
     * @param id Bike ID (must not be blank)
     * @return 200 OK
     */
    @DeleteMapping(value = "/{id}/retire", produces = MEDIA_TYPE_V1)
    public ResponseEntity<BikeResponse> retireBike(
            @RequestHeader(value = "X-Correlation-ID", required = false) String correlationId,
            @PathVariable @NotBlank(message = "Bike ID must not be blank") String id) {

        if (correlationId == null) {
            correlationId = UUID.randomUUID().toString();
        }

        log.info("Received request to retire bike of id {} [correlationId={}]", id, correlationId);

        RetireBikeCommand command = new RetireBikeCommand(
                id,
                correlationId,
                null
        );

        commandBus.dispatch(command);

        log.info("Successfully retired bike: {} [correlationId={}]", id, correlationId);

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
