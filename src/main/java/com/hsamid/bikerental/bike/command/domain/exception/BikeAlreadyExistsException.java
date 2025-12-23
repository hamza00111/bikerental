package com.hsamid.bikerental.bike.command.domain.exception;

import com.hsamid.bikerental.common.domain.exception.BusinessException;

/**
 * Thrown when trying to register a bike that already exists.
 */
public class BikeAlreadyExistsException extends BusinessException {
    private final String bikeId;

    public BikeAlreadyExistsException(String bikeId) {
        super(String.format("Bike with ID '%s' already exists", bikeId));
        this.bikeId = bikeId;
    }

    @Override
    public String getErrorCode() {
        return "BIKE_ALREADY_EXISTS";
    }

    public String getBikeId() {
        return bikeId;
    }
}
