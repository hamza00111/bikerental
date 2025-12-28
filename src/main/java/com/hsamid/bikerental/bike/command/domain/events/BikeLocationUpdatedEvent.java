package com.hsamid.bikerental.bike.command.domain.events;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.hsamid.bikerental.common.valueobjects.bike.Location;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public final class BikeLocationUpdatedEvent extends BikeEvent {

    private final String bikeId;
    private final Location newLocation;

    public BikeLocationUpdatedEvent(String bikeId,
                                    double longitude,
                                    double latitude) {
        super(bikeId);
        this.bikeId = bikeId;
        this.newLocation = new Location(latitude, longitude);
    }

    public BikeLocationUpdatedEvent(
            @JsonProperty("eventId") String eventId,
            @JsonProperty("bikeId") String bikeId,
            @JsonProperty("occurredOn") LocalDateTime occurredOn,
            @JsonProperty("eventVersion") int eventVersion,
            @JsonProperty("correlationId") String correlationId,
            @JsonProperty("causationId") String causationId,
            @JsonProperty("longitude") double longitude,
            @JsonProperty("latitude") double latitude
    ) {
        super(eventId, bikeId, occurredOn, eventVersion, correlationId, causationId);
        this.bikeId = bikeId;
        this.newLocation = new Location(latitude, longitude);
    }

    // Convenience getters for latitude and longitude
    public double getLatitude() {
        return newLocation.latitude();
    }

    public double getLongitude() {
        return newLocation.longitude();
    }
}
