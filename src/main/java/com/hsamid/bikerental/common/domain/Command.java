package com.hsamid.bikerental.common.domain;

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
}
