package com.hsamid.bikerental.common.valueobjects;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.hsamid.bikerental.bike.command.domain.exception.InvalidLocationException;
import lombok.Value;

/**
 * Value object representing a GPS location.
 * Immutable by design (using Lombok @Value).
 *
 * Uses @JsonCreator for proper Jackson deserialization from event store.
 */
@Value
public class Location {
    double latitude;
    double longitude;

    @JsonCreator
    public Location(
            @JsonProperty("latitude") double latitude,
            @JsonProperty("longitude") double longitude) {
        validateLatitude(latitude);
        validateLongitude(longitude);
        this.latitude = latitude;
        this.longitude = longitude;
    }

    private void validateLatitude(double latitude) {
        if (latitude < -90 || latitude > 90) {
            throw new InvalidLocationException(
                latitude,
                longitude,
                "Latitude must be between -90 and 90"
            );
        }
    }

    private void validateLongitude(double longitude) {
        if (longitude < -180 || longitude > 180) {
            throw new InvalidLocationException(
                latitude,
                longitude,
                "Longitude must be between -180 and 180"
            );
        }
    }

    /**
     * Calculate distance to another location in kilometers using Haversine formula.
     */
    public double distanceTo(Location other) {
        final int EARTH_RADIUS_KM = 6371;

        double latDistance = Math.toRadians(other.latitude - this.latitude);
        double lonDistance = Math.toRadians(other.longitude - this.longitude);

        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(this.latitude)) * Math.cos(Math.toRadians(other.latitude))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS_KM * c;
    }
}
