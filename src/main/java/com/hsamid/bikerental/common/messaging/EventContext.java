package com.hsamid.bikerental.common.messaging;

import java.util.UUID;

/**
 * Thread-local context for tracking correlation and causation IDs across event chains.
 * Usage:
 * 1. CommandBus sets correlationId at the start of command handling
 * 2. Event handlers set causationId when processing events that trigger new commands
 * 3. DomainEvent reads these values when constructed
 * 4. Always call clear() in finally block to prevent memory leaks
 * Correlation ID: Tracks the entire workflow/transaction (e.g., all events from a user request)
 * Causation ID: Tracks the immediate cause (the event ID that triggered this event)
 */
public class EventContext {

    private static final ThreadLocal<String> correlationId = new ThreadLocal<>();
    private static final ThreadLocal<String> causationId = new ThreadLocal<>();

    /**
     * Set the correlation ID for the current thread.
     * This should be set at the start of command processing.
     *
     * @param id the correlation ID
     */
    public static void setCorrelationId(String id) {
        correlationId.set(id);
    }

    /**
     * Get the correlation ID for the current thread.
     * If not set, generates a new UUID.
     *
     * @return the correlation ID (never null)
     */
    public static String getCorrelationId() {
        String id = correlationId.get();
        if (id == null) {
            id = UUID.randomUUID().toString();
            correlationId.set(id);
        }
        return id;
    }

    /**
     * Set the causation ID for the current thread.
     * This should be set to the previous event's ID when handling events.
     *
     * @param id the causation ID (event ID that caused this)
     */
    public static void setCausationId(String id) {
        causationId.set(id);
    }

    /**
     * Get the causation ID for the current thread.
     * Returns null for root events (those not caused by other events).
     *
     * @return the causation ID (can be null)
     */
    public static String getCausationId() {
        return causationId.get();
    }

    /**
     * Clear all context for the current thread.
     * MUST be called in finally block to prevent memory leaks.
     */
    public static void clear() {
        correlationId.remove();
        causationId.remove();
    }
}
