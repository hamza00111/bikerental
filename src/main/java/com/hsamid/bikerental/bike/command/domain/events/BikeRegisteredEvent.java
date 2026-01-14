package com.hsamid.bikerental.bike.command.domain.events;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.hsamid.bikerental.common.valueobjects.Money;
import com.hsamid.bikerental.common.valueobjects.bike.BikeStatus;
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
    private final BikeStatus status = BikeStatus.AVAILABLE;
    private final Location location;
    private final String model;
    private final String description;
    private final Money pricePerHour;
    private final Money pricePerDay;
    private final String imageUrl;

    /**
     * Constructor for creating new events (business logic).
     * Uses EventContext for correlation/causation IDs.
     */
    public BikeRegisteredEvent(String bikeId,
                               BikeType bikeType,
                               Location location,
                               String model,
                               String description,
                               Money pricePerHour,
                               Money pricePerDay,
                               String imageUrl) {
        super(bikeId);
        this.bikeId = bikeId;
        this.bikeType = bikeType;
        this.location = location;
        this.model = model;
        this.description = description;
        this.pricePerHour = pricePerHour;
        this.pricePerDay = pricePerDay;
        this.imageUrl = imageUrl;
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
            @JsonProperty("model") String model,
            @JsonProperty("description") String description,
            @JsonProperty("pricePerHour") Money pricePerHour,
            @JsonProperty("pricePerDay") Money pricePerDay,
            @JsonProperty("imageUrl") String imageUrl,
            @JsonProperty("occurredOn") LocalDateTime occurredOn,
            @JsonProperty("eventVersion") int eventVersion,
            @JsonProperty("correlationId") String correlationId,
            @JsonProperty("causationId") String causationId) {
        super(eventId, bikeId, occurredOn, eventVersion, correlationId, causationId);
        this.bikeId = bikeId;
        this.bikeType = bikeType;
        this.location = location;
        this.model = model;
        this.description = description;
        this.pricePerHour = pricePerHour;
        this.pricePerDay = pricePerDay;
        this.imageUrl = imageUrl;
    }
}
