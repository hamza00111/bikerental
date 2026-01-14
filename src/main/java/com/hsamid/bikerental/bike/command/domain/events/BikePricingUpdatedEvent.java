package com.hsamid.bikerental.bike.command.domain.events;

import com.hsamid.bikerental.common.valueobjects.Money;
import lombok.Getter;

@Getter
public final class BikePricingUpdatedEvent extends BikeEvent {

    private final String bikeId;
    private final Money pricePerHour;
    private final Money pricePerDay;

    public BikePricingUpdatedEvent(String bikeId, Money pricePerHour, Money pricePerDay) {
        super(bikeId);
        this.bikeId = bikeId;
        this.pricePerHour = pricePerHour;
        this.pricePerDay = pricePerDay;
    }
}
