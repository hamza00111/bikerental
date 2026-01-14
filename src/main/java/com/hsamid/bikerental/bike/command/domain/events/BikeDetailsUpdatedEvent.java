package com.hsamid.bikerental.bike.command.domain.events;

import lombok.Getter;

@Getter
public final class BikeDetailsUpdatedEvent extends BikeEvent {

    private final String bikeId;
    private final String model;
    private final String description;
    private final String imageUrl;


    public BikeDetailsUpdatedEvent(String bikeId, String model, String description, String imageUrl) {
        super(bikeId);
        this.bikeId = bikeId;
        this.model = model;
        this.description = description;
        this.imageUrl = imageUrl;
    }
}
