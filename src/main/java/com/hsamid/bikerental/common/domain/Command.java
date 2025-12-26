package com.hsamid.bikerental.common.domain;

import com.hsamid.bikerental.common.domain.exception.InvalidCommandException;

/**
 * Base interface for all commands in the system.
 * Commands represent intentions to change system state.
 */
public interface Command {

    /**
     * Get the aggregate ID this command targets.
     * Useful for routing, logging, and correlation.
     *
     * @return the aggregate ID (e.g., bikeId, rentalId, userId)
     */
    String getAggregateId();

    /**
     * Get the correlation ID for tracking this command through the system.
     * Must be provided - typically extracted from HTTP headers (X-Correlation-ID).
     *
     * @return the correlation ID (must not be null)
     */
    String getCorrelationId();

    /**
     * Get the causation ID - the event ID that caused this command.
     * Null for commands initiated by users (from REST API).
     * Set when an event handler dispatches a command (saga pattern).
     *
     * @return the causation ID (null for user-initiated commands)
     */
    String getCausationId();

    /***
     * Validate the command.
     * @throws InvalidCommandException if the command is invalid
     * @see InvalidCommandException */
    void validate() throws InvalidCommandException;
}
