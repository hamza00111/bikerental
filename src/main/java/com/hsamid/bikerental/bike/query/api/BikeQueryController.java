package com.hsamid.bikerental.bike.query.api;

import com.hsamid.bikerental.common.valueobjects.GeoLocation;
import com.hsamid.bikerental.common.valueobjects.bike.BikeStatus;
import com.hsamid.bikerental.bike.query.readmodel.BikeReadModel;
import com.hsamid.bikerental.bike.query.repository.BikeReadRepository;
import com.hsamid.bikerental.common.valueobjects.bike.BikeType;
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
     * Find available bikes near a location (simple query).
     * GET /api/bikes/nearby?lat=52.3676&lon=4.9041&radiusKm=5
     */
    @GetMapping(value = "/nearby", produces = MEDIA_TYPE_V1)
    public ResponseEntity<List<BikeReadModel>> findNearbyBikesSimple(
            @RequestParam double lat,
            @RequestParam double lon,
            @RequestParam(defaultValue = "5.0") double radiusKm
    ) {
        log.info("Finding bikes near ({}, {}) within {} km", lat, lon, radiusKm);

        GeoLocation location = new GeoLocation(lon, lat);
        double radiusMeters = radiusKm * 1000;

        List<BikeReadModel> bikes = bikeReadRepository.findAvailableBikesNearLocation(
                location,
                radiusMeters);

        log.info("Found {} available bikes nearby", bikes.size());

        return ResponseEntity.ok(bikes);
    }

    /**
     * Find available bikes near a location with advanced filters.
     * POST /api/bikes/nearby
     */
    @PostMapping(value = "/nearby", produces = MEDIA_TYPE_V1)
    public ResponseEntity<List<BikeReadModel>> findNearbyBikesAdvanced(
            @RequestBody BikeSearchRequest request,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size
    ) {
        log.info("Finding bikes near ({}, {}) within {} km", request.latitude, request.longitude, request.radiusKm);

        GeoLocation location = new GeoLocation(request.longitude, request.latitude);
        double radiusMeters = request.radiusKm * 1000;

        List<BikeReadModel> availableBikesNearLocation = bikeReadRepository.findAvailableBikesNearLocation(
                location,
                radiusMeters);

        List<BikeReadModel> bikes = availableBikesNearLocation.stream()
                .filter(bike -> request.bikeTypes == null || request.bikeTypes.isEmpty() || request.bikeTypes.contains(bike.getBikeType()))
                .filter(bike -> request.minPrice == null || bike.getPricePerHour() >= request.minPrice)
                .filter(bike -> request.maxPrice == null || bike.getPricePerHour() <= request.maxPrice)
                .filter(bike -> request.minRating == null || bike.getAverageRating() >= request.minRating)
                .toList();

        log.info("Found {} available bikes nearby", bikes.size());

        return ResponseEntity.ok(bikes);
    }


    public record BikeSearchRequest(
            double latitude,
            double longitude,
            double radiusKm,
            List<BikeType> bikeTypes,
            Double minPrice,
            Double maxPrice,
            Double minRating
    ) {}

    public record BikeSearchResult(
            String bikeId,
            String model,
            BikeType bikeType,
            double latitude,
            double longitude,
            double distanceKm,
            Double pricePerHour,
            Double pricePerDay,
            Double averageRating,
            Integer totalReviews,
            String imageUrl,
            BikeStatus status
    ) {}


}
