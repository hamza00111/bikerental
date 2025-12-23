package com.hsamid.bikerental.query.bike.readmodel;

import com.hsamid.bikerental.common.valueobjects.BikeStatus;
import com.hsamid.bikerental.common.valueobjects.BikeType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Read model for Bike queries stored in MongoDB.
 * This is a denormalized view optimized for reading, NOT the source of truth.
 * The event store (PostgreSQL) is the source of truth.
 *
 * MongoDB is ideal for read models because:
 * - Document-based storage matches denormalized projections
 * - Flexible schema for evolving read models
 * - Fast queries with indexes
 * - Geospatial queries for location-based searches
 *
 * This model is updated by the BikeProjection when events are published.
 */
@Document(collection = "bikes")
@CompoundIndex(name = "location_idx", def = "{'latitude': 1, 'longitude': 1}")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BikeReadModel {

    @Id
    private String bikeId;

    private BikeType bikeType;

    private Double latitude;

    private Double longitude;

    @Indexed
    private BikeStatus status;

    @Builder.Default
    private Integer totalRentals = 0;

    /**
     * Transient field to calculate distance from a given location.
     * Not persisted to database.
     */
    private transient Double distanceKm;
}
