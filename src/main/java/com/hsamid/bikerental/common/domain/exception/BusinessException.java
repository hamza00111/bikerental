package com.hsamid.bikerental.common.domain.exception;

/**
 * Base class for all business rule violations.
 * These are semantic errors where the request is well-formed but violates domain rules.
 * Results in HTTP 422 Unprocessable Entity.
 */
public abstract class BusinessException extends RuntimeException {

    protected BusinessException(String message) {
        super(message);
    }

    protected BusinessException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Get the error code for this business exception.
     * Used in Problem Details response.
     */
    public abstract String getErrorCode();
}
