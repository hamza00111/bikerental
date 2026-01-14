package com.hsamid.bikerental.common.valueobjects;

import org.springframework.data.mongodb.core.geo.GeoJsonPoint;

/**
 * GeoJSON Point representation for MongoDB geospatial queries.
 *
 * This class wraps Spring Data MongoDB's GeoJsonPoint to provide
 * a domain-specific type for location data.
 *
 * MongoDB 2dsphere index supports GeoJSON format natively, enabling:
 * - $near queries (find points near a location)
 * - $geoWithin queries (find points within a polygon/circle)
 * - $geoIntersects queries (find geometries that intersect)
 *
 * GeoJSON format: { "type": "Point", "coordinates": [longitude, latitude] }
 * Note: MongoDB stores coordinates in [longitude, latitude] order (NOT lat/lon)
 */
public class GeoLocation extends GeoJsonPoint {

    /**
     * Create a GeoJSON Point from latitude and longitude.
     *
     * @param longitude Longitude coordinate (-180 to 180)
     * @param latitude Latitude coordinate (-90 to 90)
     */
    public GeoLocation(double longitude, double latitude) {
        super(longitude, latitude);
        validateCoordinates(longitude, latitude);
    }

    /**
     * Validate coordinate ranges.
     */
    private void validateCoordinates(double longitude, double latitude) {
        if (latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException(
                String.format("Latitude must be between -90 and 90, got: %f", latitude)
            );
        }
        if (longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException(
                String.format("Longitude must be between -180 and 180, got: %f", longitude)
            );
        }
    }

    /**
     * Get latitude from GeoJSON coordinates.
     */
    public double getLatitude() {
        return getY();
    }

    /**
     * Get longitude from GeoJSON coordinates.
     */
    public double getLongitude() {
        return getX();
    }

    /**
     * Factory method to create GeoLocation from latitude and longitude.
     */
    public static GeoLocation of(double latitude, double longitude) {
        return new GeoLocation(longitude, latitude);
    }
}
