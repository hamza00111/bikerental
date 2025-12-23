package com.hsamid.bikerental.bike.query.readmodel;

import com.hsamid.bikerental.common.valueobjects.BikeStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * MongoDB repository for querying bike read models.
 * Provides optimized queries for the query side of CQRS.
 *
 * MongoDB is perfect for read models because:
 * - Fast document-based queries
 * - Built-in geospatial queries
 * - Flexible indexing
 * - Horizontal scaling
 */
@Repository
public interface BikeReadRepository extends MongoRepository<BikeReadModel, String> {

    /**
     * Find bikes by status.
     * Uses the indexed 'status' field for fast queries.
     */
    List<BikeReadModel> findByStatus(BikeStatus status);

    /**
     * Find available bikes near a location using bounding box.
     * MongoDB supports advanced geospatial queries, but we use simple range for now.
     */
    @Query("{ 'status': 'AVAILABLE', 'latitude': { $gte: ?0, $lte: ?1 }, 'longitude': { $gte: ?2, $lte: ?3 } }")
    List<BikeReadModel> findAvailableBikesNear(
        double minLat,
        double maxLat,
        double minLon,
        double maxLon
    );
}
