package com.hsamid.bikerental.bike.query.repository;

import com.hsamid.bikerental.bike.query.readmodel.BikeReadModel;
import com.hsamid.bikerental.common.valueobjects.GeoLocation;
import com.hsamid.bikerental.common.valueobjects.bike.BikeStatus;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * MongoDB repository for querying bike read models.
 *
 * Geospatial Query Methods:
 * - Uses MongoDB 2dsphere index for efficient location-based queries
 * - Supports $near (find points near a location, sorted by distance)
 * - Supports $geoWithin (find points within a circle/polygon)
 * - All geospatial queries use the 'location' GeoJSON Point field
 */
@Repository
public interface BikeReadRepository extends MongoRepository<BikeReadModel, String> {

    /**
     * Find bikes by status.
     * Uses the indexed 'status' field for fast queries.
     */
    List<BikeReadModel> findByStatus(BikeStatus status);

    /**
     * Find available bikes near a location using native MongoDB 2dsphere $near query.
     * Results are sorted by distance from the location (nearest first).
     *
     * Uses: 2dsphere index on 'location' field
     * Query: { location: { $near: { $geometry: { type: "Point", coordinates: [lon, lat] }, $maxDistance: distanceMeters } } }
     *
     * @param location Center point (use new GeoLocation(longitude, latitude))
     * @param distanceMeters Maximum distance in meters
     * @return List of bikes sorted by distance (nearest first)
     */
    @Query("{ 'status': 'AVAILABLE', 'location': { $near: { $geometry: ?0, $maxDistance: ?1 } } }")
    List<BikeReadModel> findAvailableBikesNearLocation(GeoJsonPoint location, double distanceMeters);

}
