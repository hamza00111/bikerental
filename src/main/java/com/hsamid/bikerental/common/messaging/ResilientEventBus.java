package com.hsamid.bikerental.common.messaging;

import com.hsamid.bikerental.common.alerting.AlertLevel;
import com.hsamid.bikerental.common.alerting.AlertingService;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.domain.EventStore;
import com.hsamid.bikerental.common.messaging.dlq.DLQWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.retry.support.RetryTemplate;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Resilient implementation of EventBus with automatic retry and DLQ support.
 * Uses Spring Retry for exponential backoff and retry management.
 * Can be configured with context-specific DLQ writers for bounded context isolation.
 *
 * Note: This class is NOT annotated with @Component. Instead, context-specific beans
 * are created in BikeEventBusConfiguration and UserEventBusConfiguration with their
 * respective DLQ writers to maintain bounded context isolation.
 */
public class ResilientEventBus implements EventBus {

    private static final Logger log = LoggerFactory.getLogger(ResilientEventBus.class);

    private final Map<Class<? extends DomainEvent>, List<EventHandler<?>>> handlers = new ConcurrentHashMap<>();
    private final DLQWriter dlqWriter;
    private final EventStore<String> eventStore;
    private final AlertingService alertingService;
    private final RetryTemplate retryTemplate;

    public ResilientEventBus(DLQWriter dlqWriter,
                            EventStore<String> eventStore,
                            AlertingService alertingService,
                            RetryTemplate projectionRetryTemplate) {
        this.dlqWriter = dlqWriter;
        this.eventStore = eventStore;
        this.alertingService = alertingService;
        this.retryTemplate = projectionRetryTemplate;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void publish(DomainEvent event) {
        Class<? extends DomainEvent> eventType = event.getClass();
        List<EventHandler<?>> eventHandlers = handlers.get(eventType);

        if (eventHandlers == null || eventHandlers.isEmpty()) {
            log.debug("No handlers registered for event type: {}", eventType.getSimpleName());
            return;
        }

        log.debug("Publishing event {} to {} handlers", event.getEventType(), eventHandlers.size());

        for (EventHandler<?> handler : eventHandlers) {
            publishToHandler(event, (EventHandler<DomainEvent>) handler);
        }
    }

    @Override
    public void subscribe(Class<? extends DomainEvent> eventType, EventHandler<?> handler) {
        handlers.computeIfAbsent(eventType, k -> new CopyOnWriteArrayList<>()).add(handler);
        log.info("Subscribed handler {} to event type {}", handler.getClass().getSimpleName(), eventType.getSimpleName());
    }

    /**
     * Clear all registered handlers. For testing purposes only.
     */
    public void clearHandlers() {
        handlers.clear();
    }

    /**
     * Publish event to a specific handler with retry logic and DLQ support.
     */
    private void publishToHandler(DomainEvent event, EventHandler<DomainEvent> handler) {
        try {
            retryTemplate.execute(
                context -> {
                    int attempt = context.getRetryCount();
                    if (attempt > 0) {
                        log.info("Retrying event {} with handler {} (attempt {})",
                                event.getEventId(), handler.getClass().getSimpleName(),
                                attempt + 1);
                    }

                    handler.handle(event);

                    if (attempt > 0) {
                        log.info("Event {} successfully processed by {} after {} retries",
                                event.getEventId(), handler.getClass().getSimpleName(), attempt);
                    }
                    return null;
                },

                context -> {
                    Throwable lastException = context.getLastThrowable();
                    int retryCount = context.getRetryCount();

                    log.error("Max retries exceeded for event {} with handler {}. Sending to DLQ.",
                            event.getEventId(), handler.getClass().getSimpleName(), lastException);

                    sendToDLQ(event, handler, lastException, retryCount);
                    sendAlert(event, handler, lastException);

                    return null;
                }
            );

        } catch (Exception e) {
            log.error("Unexpected error in retry framework for event {} with handler {}",
                    event.getEventId(), handler.getClass().getSimpleName(), e);
            sendToDLQ(event, handler, e, 0);
            sendAlert(event, handler, e);
        }
    }

    /**
     * Send failed event to Dead Letter Queue.
     */
    private void sendToDLQ(DomainEvent event, EventHandler<DomainEvent> handler, Throwable exception, int retryCount) {
        Long globalSequence = eventStore.getGlobalSequenceByEventId(event.getEventId());
        dlqWriter.saveFailedProjection(event, handler, exception, retryCount, globalSequence);
    }

    /**
     * Send alert for projection failure.
     */
    private void sendAlert(DomainEvent event, EventHandler<DomainEvent> handler, Throwable exception) {
        String alertTitle = "Projection Failure - Max Retries Exceeded";
        String alertMessage = String.format(
                "Event: %s, Handler: %s, Error: %s",
                event.getEventId(),
                handler.getClass().getSimpleName(),
                exception == null ? "UNKNOWN" : exception.getMessage()
        );

        alertingService.sendAlert(alertTitle, alertMessage, AlertLevel.WARNING);
    }
}
