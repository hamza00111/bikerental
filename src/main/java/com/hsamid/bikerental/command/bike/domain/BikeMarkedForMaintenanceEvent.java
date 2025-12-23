package com.hsamid.bikerental.command.bike.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.hsamid.bikerental.common.domain.DomainEvent;
import lombok.Getter;

/**
 * Event indicating that a bike has been marked for maintenance.
 *
 * Uses @JsonCreator for proper Jackson deserialization from event store.
 */
@Getter
public class BikeMarkedForMaintenanceEvent extends DomainEvent {

    private final String bikeId;

    @JsonCreator
    public BikeMarkedForMaintenanceEvent(@JsonProperty("bikeId") String bikeId) {
        super(bikeId);
        this.bikeId = bikeId;
    }
}
