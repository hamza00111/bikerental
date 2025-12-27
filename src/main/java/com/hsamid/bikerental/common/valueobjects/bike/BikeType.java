package com.hsamid.bikerental.common.valueobjects.bike;

import lombok.Getter;

/**
 * Enum representing different types of bikes available for rental.
 */
@Getter
public enum BikeType {
    MOUNTAIN("Mountain Bike"),
    CITY("City Bike"),
    ELECTRIC("Electric Bike"),
    KIDS("Kids Bike");

    private final String displayName;

    BikeType(String displayName) {
        this.displayName = displayName;
    }

}
