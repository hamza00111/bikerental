package com.hsamid.bikerental.infrastructure.eventbus;

import com.hsamid.bikerental.common.domain.DomainEvent;

/**
 * Functional interface for handling domain events.
 * Typically implemented by projections to update read models.
 */
@FunctionalInterface
public interface EventHandler {
    /**
     * Handle a domain event.
     *
     * @param event The event to handle
     */
    void handle(DomainEvent event);
}
