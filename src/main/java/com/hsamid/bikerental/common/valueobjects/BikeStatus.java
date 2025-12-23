package com.hsamid.bikerental.common.valueobjects;

/**
 * Enum representing the current status of a bike.
 */
public enum BikeStatus {
    AVAILABLE("Available for rental"),
    IN_USE("Currently rented"),
    MAINTENANCE("Under maintenance"),
    RETIRED("Retired from service");

    private final String description;

    BikeStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
