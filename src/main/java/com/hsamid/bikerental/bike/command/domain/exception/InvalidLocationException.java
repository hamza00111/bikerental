package com.hsamid.bikerental.bike.command.domain.exception;

import com.hsamid.bikerental.common.domain.exception.BusinessException;

/**
 * Thrown when location coordinates are invalid.
 */
public class InvalidLocationException extends BusinessException {
    private final double latitude;
    private final double longitude;

    public InvalidLocationException(double latitude, double longitude, String reason) {
        super(String.format("Invalid location (%.6f, %.6f): %s", latitude, longitude, reason));
        this.latitude = latitude;
        this.longitude = longitude;
    }

    @Override
    public String getErrorCode() {
        return "INVALID_LOCATION";
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }
}
