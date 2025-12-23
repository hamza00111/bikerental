package com.hsamid.bikerental.bike.command.infrastructure.eventstore;

/**
 * Exception thrown when trying to load an aggregate that doesn't exist.
 */
public class AggregateNotFoundException extends RuntimeException {
    public AggregateNotFoundException(String message) {
        super(message);
    }
}
