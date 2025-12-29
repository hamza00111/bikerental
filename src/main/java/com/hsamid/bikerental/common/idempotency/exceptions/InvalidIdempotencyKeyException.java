package com.hsamid.bikerental.common.idempotency.exceptions;

/**
 * Exception thrown when idempotency key format is invalid.
 */
public class InvalidIdempotencyKeyException extends RuntimeException {

    public InvalidIdempotencyKeyException(String message) {
        super(message);
    }
}
