package com.hsamid.bikerental.bike.query.readmodel;

import com.hsamid.bikerental.common.valueobjects.GeoLocation;
import com.hsamid.bikerental.common.valueobjects.bike.BikeStatus;
import com.hsamid.bikerental.common.valueobjects.bike.BikeType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexType;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexed;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Read model for Bike queries stored in MongoDB.
 *
 * Geospatial Indexing:
 * - Uses MongoDB 2dsphere index for native geospatial queries
 * - Supports GeoJSON Point format: { "type": "Point", "coordinates": [lon, lat] }
 * - Enables $near, $geoWithin, and $geoIntersects queries
 * - Legacy latitude/longitude fields kept for backward compatibility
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

    /**
     * GeoJSON Point for native MongoDB geospatial queries.
     * 2dsphere index enables efficient location-based queries.
     */
    @GeoSpatialIndexed(type = GeoSpatialIndexType.GEO_2DSPHERE, name = "location_2dsphere")
    private GeoLocation location;

    /**
     * Legacy fields for backward compatibility.
     * Use 'location' field for new geospatial queries.
     */
    private Double latitude;

    private Double longitude;

    @Indexed
    private BikeStatus status;

    @Builder.Default
    private Integer totalRentals = 0;

    private String model;

    private String description;

    private String imageUrl;

    private Double pricePerHour;

    private Double pricePerDay;

    private String currency;

    private Double averageRating;

    private Integer totalReviews;

    /**
     * Transient field to calculate distance from a given location.
     * Not persisted to database.
     */
    private transient Double distanceKm;
}
