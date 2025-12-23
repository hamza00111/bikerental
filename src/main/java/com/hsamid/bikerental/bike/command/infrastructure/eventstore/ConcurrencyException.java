package com.hsamid.bikerental.bike.command.infrastructure.eventstore;

/**
 * Exception thrown when optimistic locking fails.
 * This happens when two processes try to modify the same aggregate concurrently.
 */
public class ConcurrencyException extends RuntimeException {
    public ConcurrencyException(String message) {
        super(message);
    }

    public ConcurrencyException(String message, Throwable cause) {
        super(message, cause);
    }
}
