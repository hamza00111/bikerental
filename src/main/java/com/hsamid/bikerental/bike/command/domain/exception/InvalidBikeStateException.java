package com.hsamid.bikerental.bike.command.domain.exception;

import com.hsamid.bikerental.common.domain.exception.BusinessException;
import com.hsamid.bikerental.common.valueobjects.bike.BikeStatus;
import lombok.Getter;

/**
 * Thrown when trying to perform an operation that's not allowed in the current bike state.
 */
@Getter
public class InvalidBikeStateException extends BusinessException {
    private final String bikeId;
    private final BikeStatus currentStatus;
    private final String attemptedOperation;

    public InvalidBikeStateException(String bikeId, BikeStatus currentStatus, String attemptedOperation) {
        super(String.format(
            "Cannot %s bike '%s' - current status is %s",
            attemptedOperation, bikeId, currentStatus
        ));
        this.bikeId = bikeId;
        this.currentStatus = currentStatus;
        this.attemptedOperation = attemptedOperation;
    }

    @Override
    public String getErrorCode() {
        return "INVALID_BIKE_STATE";
    }

}
