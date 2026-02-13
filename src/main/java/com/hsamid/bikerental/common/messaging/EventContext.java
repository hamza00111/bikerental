package com.hsamid.bikerental.common.messaging;

import org.slf4j.MDC;

/**
 * Thread-local context for tracking correlation, causation, and aggregate IDs across event chains.
 * Also manages SLF4J MDC (Mapped Diagnostic Context) for structured logging.
 * Usage:
 * 1. CommandBus sets correlationId, aggregateId, and causationId at the start of command handling
 * 2. Event handlers set causationId when processing events that trigger new commands
 * 3. DomainEvent reads these values when constructed
 * 4. Always call clear() in finally block to prevent memory leaks
 * Correlation ID: Tracks the entire workflow/transaction (e.g., all events from a user request)
 * Causation ID: Tracks the immediate cause (the command ID that produced this event)
 * Aggregate ID: The ID of the aggregate being operated on (e.g., bikeId, userId)
 */
public class EventContext {

    private static final ThreadLocal<String> correlationId = new ThreadLocal<>();
    private static final ThreadLocal<String> causationId = new ThreadLocal<>();
    private static final ThreadLocal<String> aggregateId = new ThreadLocal<>();

    public static void setCorrelationId(String id) {
        correlationId.set(id);
        if (id != null) {
            MDC.put("correlationId", id);
        } else {
            MDC.remove("correlationId");
        }
    }

    /**
     * Get the correlation ID for the current thread.
     * Returns null if not set — callers must ensure it was set via CommandBus.
     */
    public static String getCorrelationId() {
        return correlationId.get();
    }

    public static void setCausationId(String id) {
        causationId.set(id);
        if (id != null) {
            MDC.put("causationId", id);
        } else {
            MDC.remove("causationId");
        }
    }

    public static String getCausationId() {
        return causationId.get();
    }

    public static void setAggregateId(String id) {
        aggregateId.set(id);
        if (id != null) {
            MDC.put("aggregateId", id);
        } else {
            MDC.remove("aggregateId");
        }
    }

    public static String getAggregateId() {
        return aggregateId.get();
    }

    /**
     * Clear all context for the current thread.
     * MUST be called in finally block to prevent memory leaks.
     * Also clears MDC to prevent context leakage between requests.
     */
    public static void clear() {
        correlationId.remove();
        causationId.remove();
        aggregateId.remove();
        MDC.clear();
    }
}
