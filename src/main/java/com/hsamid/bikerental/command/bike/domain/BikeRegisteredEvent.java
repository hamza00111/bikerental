package com.hsamid.bikerental.command.bike.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.valueobjects.BikeType;
import com.hsamid.bikerental.common.valueobjects.Location;
import lombok.Getter;

/**
 * Event indicating that a new bike has been registered in the system.
 * This is a fact that has happened in the domain.
 *
 * Uses @JsonCreator for proper Jackson deserialization from event store.
 */
@Getter
public class BikeRegisteredEvent extends DomainEvent {
    private final String bikeId;
    private final BikeType bikeType;
    private final Location location;

    @JsonCreator
    public BikeRegisteredEvent(
            @JsonProperty("bikeId") String bikeId,
            @JsonProperty("bikeType") BikeType bikeType,
            @JsonProperty("location") Location location) {
        super(bikeId);
        this.bikeId = bikeId;
        this.bikeType = bikeType;
        this.location = location;
    }
}
