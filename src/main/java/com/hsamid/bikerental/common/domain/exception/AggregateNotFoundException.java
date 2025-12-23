package com.hsamid.bikerental.common.domain.exception;

/**
 * Thrown when trying to operate on an aggregate that doesn't exist.
 * Results in HTTP 404 Not Found.
 */
public class AggregateNotFoundException extends RuntimeException {
    private final String aggregateId;
    private final String aggregateType;

    public AggregateNotFoundException(String aggregateType, String aggregateId) {
        super(String.format("%s with ID '%s' not found", aggregateType, aggregateId));
        this.aggregateId = aggregateId;
        this.aggregateType = aggregateType;
    }

    public String getAggregateId() {
        return aggregateId;
    }

    public String getAggregateType() {
        return aggregateType;
    }
}
