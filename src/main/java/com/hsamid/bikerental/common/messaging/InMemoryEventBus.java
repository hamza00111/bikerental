package com.hsamid.bikerental.common.messaging;

import com.hsamid.bikerental.common.domain.DomainEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In-memory implementation of EventBus.
 * Suitable for single-instance deployments and development.
 * For production with multiple instances, use KafkaEventBus.
 */
@Component
public class InMemoryEventBus implements EventBus {
    private static final Logger log = LoggerFactory.getLogger(InMemoryEventBus.class);

    private final Map<Class<? extends DomainEvent>, List<EventHandler<?>>> handlers = new ConcurrentHashMap<>();

    @Override
    @SuppressWarnings("unchecked")
    public void publish(DomainEvent event) {
        Class<? extends DomainEvent> eventType = event.getClass();
        List<EventHandler<?>> eventHandlers = handlers.get(eventType);

        if (eventHandlers == null || eventHandlers.isEmpty()) {
            log.debug("No handlers registered for event type: {}", eventType.getSimpleName());
            return;
        }

        log.debug("Publishing event {} to {} handlers", event.getClass().getSimpleName(), eventHandlers.size());

        for (EventHandler<?> handler : eventHandlers) {
            try {
                ((EventHandler<DomainEvent>) handler).handle(event);
            } catch (Exception e) {
                log.error("Error handling event {} by handler {}", event.getClass().getSimpleName(), handler.getClass().getSimpleName(), e);
            }
        }
    }

    @Override
    public void subscribe(Class<? extends DomainEvent> eventType, EventHandler<?> handler) {
        handlers.computeIfAbsent(eventType, k -> new CopyOnWriteArrayList<>()).add(handler);
        log.info("Subscribed handler {} to event type {}", handler.getClass().getSimpleName(), eventType.getSimpleName());
    }
}
