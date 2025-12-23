package com.hsamid.bikerental.bike.command.domain.events;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * Event indicating that a bike has been retired from service.
 */
@Getter
public final class BikeRetiredEvent extends BikeEvent {

    private final String bikeId;

    /**
     * Constructor for creating new events (business logic).
     */
    public BikeRetiredEvent(String bikeId) {
        super(bikeId);
        this.bikeId = bikeId;
    }

    /**
     * Constructor for Jackson deserialization from event store.
     * This is called when replaying events to reconstruct aggregate state.
     */
    @JsonCreator
    public BikeRetiredEvent(
            @JsonProperty("eventId") String eventId,
            @JsonProperty("bikeId") String bikeId,
            @JsonProperty("occurredOn") LocalDateTime occurredOn,
            @JsonProperty("eventVersion") int eventVersion) {
        super(eventId, bikeId, occurredOn, eventVersion);
        this.bikeId = bikeId;
    }
}
