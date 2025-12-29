package com.hsamid.bikerental.bike.command.domain.events;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.hsamid.bikerental.common.valueobjects.bike.BikeType;
import com.hsamid.bikerental.common.valueobjects.bike.Location;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * Event indicating that a new bike has been registered in the system.
 */
@Getter
public final class BikeRegisteredEvent extends BikeEvent {
    private final String bikeId;
    private final BikeType bikeType;
    private final Location location;

    /**
     * Constructor for creating new events (business logic).
     */
    public BikeRegisteredEvent(String bikeId,
                               BikeType bikeType,
                               Location location,
                               String correlationId,
                               String causationId) {
        super(bikeId, correlationId, causationId);
        this.bikeId = bikeId;
        this.bikeType = bikeType;
        this.location = location;
    }

    /**
     * Constructor for Jackson deserialization from event store.
     * This is called when replaying events to reconstruct aggregate state.
     */
    @JsonCreator
    public BikeRegisteredEvent(
            @JsonProperty("eventId") String eventId,
            @JsonProperty("bikeId") String bikeId,
            @JsonProperty("bikeType") BikeType bikeType,
            @JsonProperty("location") Location location,
            @JsonProperty("occurredOn") LocalDateTime occurredOn,
            @JsonProperty("eventVersion") int eventVersion,
            @JsonProperty("correlationId") String correlationId,
            @JsonProperty("causationId") String causationId) {
        super(eventId, bikeId, occurredOn, eventVersion, correlationId, causationId);
        this.bikeId = bikeId;
        this.bikeType = bikeType;
        this.location = location;
    }
}
