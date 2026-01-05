package com.hsamid.bikerental.common.messaging;

import com.hsamid.bikerental.common.alerting.AlertLevel;
import com.hsamid.bikerental.common.alerting.AlertingService;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.domain.EventStore;
import com.hsamid.bikerental.common.logging.MessageLogger;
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
 * Includes Axon Framework-style logging for event lifecycle and performance tracking.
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
        // Log event publication (Axon-style)
        MessageLogger.logEventPublished(event);

        Class<? extends DomainEvent> eventType = event.getClass();
        List<EventHandler<?>> eventHandlers = handlers.get(eventType);

        if (eventHandlers == null || eventHandlers.isEmpty()) {
            log.debug("No handlers registered for event type: {}", eventType.getSimpleName());
            return;
        }

        // Log dispatching to handlers
        MessageLogger.logEventDispatching(event, eventHandlers.size());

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
     * Sets MDC context from event for tracing across all retries.
     * Includes performance timing and Axon-style logging.
     */
    private void publishToHandler(DomainEvent event, EventHandler<DomainEvent> handler) {
        long startTime = System.currentTimeMillis();

        try {
            // Set MDC context from event for tracing
            EventContext.setCorrelationId(event.getCorrelationId());
            EventContext.setAggregateId(event.getAggregateId());
            if (event.getCausationId() != null) {
                EventContext.setCausationId(event.getCausationId());
            }

            // Log handler start
            MessageLogger.logEventHandlerStart(event, handler);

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

            // Log successful handling with timing
            long executionTime = System.currentTimeMillis() - startTime;
            MessageLogger.logEventHandlerSuccess(event, handler, executionTime);

        } catch (Exception e) {
            long executionTime = System.currentTimeMillis() - startTime;

            // Log handler failure with timing
            MessageLogger.logEventHandlerFailure(event, handler, e, executionTime);

            log.error("Unexpected error in retry framework for event {} with handler {}",
                    event.getEventId(), handler.getClass().getSimpleName(), e);
            sendToDLQ(event, handler, e, 0);
            sendAlert(event, handler, e);
        } finally {
            // Clear MDC context to prevent leakage
            EventContext.clear();
        }
    }

    /**
     * Send failed event to Dead Letter Queue with full context logging.
     */
    private void sendToDLQ(DomainEvent event, EventHandler<DomainEvent> handler, Throwable exception, int retryCount) {
        // Log DLQ entry with full context (Axon-style)
        MessageLogger.logSendingToDLQ(event, handler.getClass().getSimpleName(), exception, retryCount);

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
