package com.hsamid.bikerental.common.valueobjects.bike;

import lombok.Getter;

/**
 * Enum representing the current status of a bike.
 */
@Getter
public enum BikeStatus {
    AVAILABLE("Available for rental"),
    IN_USE("Currently rented"),
    MAINTENANCE("Under maintenance"),
    RETIRED("Retired from service");

    private final String description;

    BikeStatus(String description) {
        this.description = description;
    }

}
