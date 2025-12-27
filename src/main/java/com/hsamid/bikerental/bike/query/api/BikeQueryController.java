package com.hsamid.bikerental.bike.query.api;

import com.hsamid.bikerental.common.valueobjects.bike.BikeStatus;
import com.hsamid.bikerental.bike.query.readmodel.BikeReadModel;
import com.hsamid.bikerental.bike.query.repository.BikeReadRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for bike queries (read operations).
 */
@RestController
@RequestMapping("/api/bikes")
public class BikeQueryController {
    private static final Logger log = LoggerFactory.getLogger(BikeQueryController.class);

    private static final String MEDIA_TYPE_V1 = "application/vnd.bikerental.bike-v1+json";

    private final BikeReadRepository bikeReadRepository;

    public BikeQueryController(BikeReadRepository bikeReadRepository) {
        this.bikeReadRepository = bikeReadRepository;
    }

    /**
     * List all bikes, optionally filtered by status.
     * GET /api/bikes?status=AVAILABLE
     */
    @GetMapping(produces = MEDIA_TYPE_V1)
    public ResponseEntity<List<BikeReadModel>> listBikes(
        @RequestParam(required = false) BikeStatus status
    ) {
        log.info("Querying bikes with status filter: {}", status);

        List<BikeReadModel> bikes = status != null
            ? bikeReadRepository.findByStatus(status)
            : bikeReadRepository.findAll();

        log.info("Found {} bikes", bikes.size());

        return ResponseEntity.ok(bikes);
    }

    /**
     * Get a specific bike by ID.
     * GET /api/bikes/{bikeId}
     */
    @GetMapping(value = "/{bikeId}", produces = MEDIA_TYPE_V1)
    public ResponseEntity<BikeReadModel> getBike(@PathVariable String bikeId) {
        log.info("Querying bike: {}", bikeId);

        return bikeReadRepository.findById(bikeId)
            .map(bike -> {
                log.info("Found bike: {}", bikeId);
                return ResponseEntity.ok(bike);
            })
            .orElseGet(() -> {
                log.warn("Bike not found: {}", bikeId);
                return ResponseEntity.notFound().build();
            });
    }

    /**
     * Find available bikes near a location.
     * GET /api/bikes/nearby?lat=40.7128&lon=-74.0060&radius=5
     */
    @GetMapping(value = "/nearby", produces = MEDIA_TYPE_V1)
    public ResponseEntity<List<BikeReadModel>> findNearbyBikes(
        @RequestParam double lat,
        @RequestParam double lon,
        @RequestParam(defaultValue = "5.0") double radiusKm
    ) {
        log.info("Finding bikes near ({}, {}) within {} km", lat, lon, radiusKm);

        // Convert radius to approximate degrees (rough approximation)
        double radiusDegrees = radiusKm / 111.0; // 1 degree ≈ 111 km

        List<BikeReadModel> bikes = bikeReadRepository.findAvailableBikesNear(
            lat - radiusDegrees,
            lat + radiusDegrees,
            lon - radiusDegrees,
            lon + radiusDegrees
        );

        log.info("Found {} available bikes nearby", bikes.size());

        return ResponseEntity.ok(bikes);
    }
}
