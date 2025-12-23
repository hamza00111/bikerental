package com.hsamid.bikerental.bike.command.domain.events;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.hsamid.bikerental.common.valueobjects.BikeType;
import com.hsamid.bikerental.common.valueobjects.Location;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * Event indicating that a new bike has been registered in the system.
 * This is a fact that has happened in the domain.
 *
 * IMPORTANT: This must be declared as 'final' because it extends a sealed class.
 *
 * Jackson Deserialization:
 * - @JsonCreator tells Jackson which constructor to use when loading from event store
 * - @JsonProperty maps JSON fields to constructor parameters
 * - This ensures events can be reconstructed from the event store
 */
@Getter
public final class BikeRegisteredEvent extends BikeEvent {
    private final String bikeId;
    private final BikeType bikeType;
    private final Location location;

    /**
     * Constructor for creating new events (business logic).
     */
    public BikeRegisteredEvent(String bikeId, BikeType bikeType, Location location) {
        super(bikeId);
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
            @JsonProperty("eventVersion") int eventVersion) {
        super(eventId, bikeId, occurredOn, eventVersion);
        this.bikeId = bikeId;
        this.bikeType = bikeType;
        this.location = location;
    }
}
