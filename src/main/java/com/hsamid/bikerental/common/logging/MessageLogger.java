package com.hsamid.bikerental.common.logging;

import com.hsamid.bikerental.common.domain.Command;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.messaging.EventHandler;
import lombok.extern.slf4j.Slf4j;
import net.logstash.logback.marker.Markers;

/**
 * Centralized logging utility for messages (commands/events) in Axon Framework style.
 * Provides consistent, structured logging across the application.
 * <p>
 * Log format inspiration from Axon Framework:
 * - Boxed format for important lifecycle events
 * - Symbols for status (✓ success, ✗ failure, → in progress)
 * - Timing information for performance tracking
 * - Full context on errors for debugging
 */
@Slf4j
public class MessageLogger {

    private MessageLogger() {
        // Utility class - prevent instantiation
    }

    // ==================== Command Logging ====================

    /**
     * Log when a command is received (before handling).
     * Uses boxed format for visibility.
     *
     * @param command The command being received
     */
    public static void logCommandReceived(Command command) {
        log.info("╔══ Command Received ══");
        log.info("║ Type: {}", command.getClass().getSimpleName());
        log.info("║ AggregateId: {}", command.getAggregateId());
        log.info("║ CorrelationId: {}", command.getCorrelationId());
        if (command.getCausationId() != null) {
            log.info("║ CausationId: {}", command.getCausationId());
        }
        log.info("╚════════════════════");
    }

    /**
     * Log successful command handling with execution time.
     *
     * @param command    The command that was handled
     * @param durationMs Execution time in milliseconds
     */
    public static void logCommandSuccess(Command command, long durationMs) {
        log.info(Markers.append("executionTimeMs", durationMs)
                        .and(Markers.append("commandType", command.getClass().getSimpleName()))
                        .and(Markers.append("status", "success")),
                "✓ Command handled successfully: {} in {}ms",
                command.getClass().getSimpleName(),
                durationMs);

    }

    /**
     * Log failed command handling with full error context.
     * Includes command details for debugging.
     *
     * @param command    The command that failed
     * @param exception  The exception that occurred
     * @param durationMs Execution time before failure
     */
    public static void logCommandFailure(Command command, Exception exception, long durationMs) {
        log.error("╔══ Command Failed ══");
        log.error("║ Type: {}", command.getClass().getSimpleName());
        log.error("║ AggregateId: {}", command.getAggregateId());
        log.error("║ Duration: {}ms", durationMs);
        log.error("║ Error: {}", exception.getMessage());
        log.error("╚════════════════════");
        log.error("Exception details:", exception);
    }

    // ==================== Event Logging ====================

    /**
     * Log when an event is published (before dispatching to handlers).
     *
     * @param event The event being published
     */
    public static void logEventPublished(DomainEvent event) {
        log.info("→ Event published: {} [eventId={}, aggregateId={}, version={}]",
                event.getClass().getSimpleName(),
                event.getEventId(),
                event.getAggregateId(),
                event.getEventVersion());
    }

    /**
     * Log successful event handler execution with timing.
     * Uses DEBUG level as this can be verbose in production.
     *
     * @param event      The event that was handled
     * @param handler    The handler that processed the event
     * @param durationMs Execution time in milliseconds
     */
    public static void logEventHandlerSuccess(DomainEvent event, EventHandler<?> handler, long durationMs) {
        log.debug("✓ Event handled: {} by {} in {}ms",
                event.getClass().getSimpleName(),
                handler.getClass().getSimpleName(),
                durationMs);
    }

    /**
     * Log failed event handler execution with context.
     *
     * @param event      The event that failed to be handled
     * @param handler    The handler that failed
     * @param exception  The exception that occurred
     * @param durationMs Execution time before failure
     */
    public static void logEventHandlerFailure(DomainEvent event, EventHandler<?> handler,
                                              Exception exception, long durationMs) {
        log.error("✗ Event handling failed: {} by {} after {}ms - {}",
                event.getClass().getSimpleName(),
                handler.getClass().getSimpleName(),
                durationMs,
                exception.getMessage());
    }

    /**
     * Log when starting to handle an event.
     * Uses DEBUG level for detailed tracing.
     *
     * @param event   The event being handled
     * @param handler The handler processing the event
     */
    public static void logEventHandlerStart(DomainEvent event, EventHandler<?> handler) {
        log.debug("→ Handling event: {} with handler: {}",
                event.getClass().getSimpleName(),
                handler.getClass().getSimpleName());
    }

    /**
     * Log event dispatching summary.
     *
     * @param event        The event being dispatched
     * @param handlerCount Number of handlers registered for this event
     */
    public static void logEventDispatching(DomainEvent event, int handlerCount) {
        log.debug("Dispatching event {} to {} handler(s)",
                event.getClass().getSimpleName(), handlerCount);
    }

    // ==================== Aggregate Lifecycle Logging ====================

    /**
     * Log when creating a new aggregate instance.
     *
     * @param aggregateType The type of aggregate being created
     * @param aggregateId   The ID of the new aggregate
     */
    public static void logAggregateCreation(String aggregateType, String aggregateId) {
        log.debug("Creating new aggregate [type={}, aggregateId={}]",
                aggregateType, aggregateId);
    }

    /**
     * Log when loading an aggregate from the event store.
     *
     * @param aggregateId The ID of the aggregate being loaded
     * @param eventCount  Number of events to replay
     */
    public static void logAggregateLoading(String aggregateId, int eventCount) {
        log.debug("Loading aggregate from event store [aggregateId={}, eventCount={}]",
                aggregateId, eventCount);
    }

    /**
     * Log successful aggregate loading with final version.
     *
     * @param aggregateId    The ID of the loaded aggregate
     * @param currentVersion The current version after loading
     */
    public static void logAggregateLoaded(String aggregateId, long currentVersion) {
        log.debug("Aggregate loaded successfully [aggregateId={}, currentVersion={}]",
                aggregateId, currentVersion);
    }

    // ==================== Event Store Logging ====================

    /**
     * Log event store query for debugging and performance tracking.
     *
     * @param aggregateId The aggregate ID being queried
     */
    public static void logEventStoreQuery(String aggregateId) {
        log.debug("Querying event store [aggregateId={}]", aggregateId);
    }

    /**
     * Log event store query completion with timing.
     *
     * @param aggregateId The aggregate ID that was queried
     * @param eventCount  Number of events retrieved
     * @param queryTimeMs Query execution time in milliseconds
     */
    public static void logEventStoreQueryComplete(String aggregateId, int eventCount, long queryTimeMs) {
        log.debug("Event store query completed [aggregateId={}, eventCount={}, queryTimeMs={}]",
                aggregateId, eventCount, queryTimeMs);
    }

    // ==================== DLQ Logging ====================

    /**
     * Log when sending an event to Dead Letter Queue with full context.
     * Includes all relevant information for debugging failed events.
     *
     * @param event       The event being sent to DLQ
     * @param handlerName The handler that failed to process it
     * @param exception   The exception that caused the failure
     * @param retryCount  Number of retries attempted
     */
    public static void logSendingToDLQ(DomainEvent event, String handlerName,
                                       Throwable exception, int retryCount) {
        log.error("╔══ Sending Event to DLQ ══");
        log.error("║ Event Type: {}", event.getClass().getSimpleName());
        log.error("║ Event ID: {}", event.getEventId());
        log.error("║ Aggregate ID: {}", event.getAggregateId());
        log.error("║ Event Version: {}", event.getEventVersion());
        log.error("║ Handler: {}", handlerName);
        log.error("║ Retry Count: {}", retryCount);
        log.error("║ Error: {}", exception.getMessage());
        if (log.isDebugEnabled()) {
            // Only log full payload at DEBUG level to avoid cluttering production logs
            log.error("║ Event Payload: {}", event);
        }
        log.error("╚════════════════════");
    }
}
