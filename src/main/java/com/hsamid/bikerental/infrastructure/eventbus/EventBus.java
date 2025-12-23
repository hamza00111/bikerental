package com.hsamid.bikerental.infrastructure.eventbus;

import com.hsamid.bikerental.common.domain.DomainEvent;

/**
 * Event Bus for publishing domain events to interested subscribers.
 * Decouples event producers from event consumers.
 */
public interface EventBus {

    /**
     * Publish an event to all registered handlers.
     *
     * @param event The event to publish
     */
    void publish(DomainEvent event);

    /**
     * Subscribe a handler to a specific event type.
     *
     * @param eventType The type of event to subscribe to
     * @param handler The handler to invoke when events of this type are published
     */
    void subscribe(Class<? extends DomainEvent> eventType, EventHandler handler);
}
