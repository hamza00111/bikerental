package com.hsamid.bikerental.common.domain;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry mapping logical event type names to event classes and vice versa.
 *
 * This decouples event storage from Java package structure, allowing:
 * - Package refactoring without breaking historical events
 * - Microservices migration with different package structures
 * - Event versioning (e.g., "bike.registered.v2")
 * - Event schema evolution
 *
 * Each bounded context (bike, user) registers its own events at application startup.
 *
 * Logical naming convention: "{aggregate}.{event}.{version}"
 * - aggregate: lowercase aggregate name (bike, user)
 * - event: lowercase event action (registered, updated, verified)
 * - version: v1, v2, etc. (optional, defaults to v1)
 */
public final class EventTypeRegistry {

    private static final Logger log = LoggerFactory.getLogger(EventTypeRegistry.class);

    // Map logical event type names to Java classes
    private static final Map<String, Class<? extends DomainEvent>> TYPE_TO_CLASS = new ConcurrentHashMap<>();

    // Map Java classes to logical event type names
    private static final Map<Class<? extends DomainEvent>, String> CLASS_TO_TYPE = new ConcurrentHashMap<>();

    private EventTypeRegistry() {
        // Prevent instantiation
    }

    /**
     * Register a bidirectional mapping between logical event type and class.
     * Called by each bounded context at application startup.
     *
     * @param eventType the logical event type name
     * @param eventClass the event class
     */
    public static void register(String eventType, Class<? extends DomainEvent> eventClass) {
        TYPE_TO_CLASS.put(eventType, eventClass);
        CLASS_TO_TYPE.put(eventClass, eventType);
        log.info("Registered event type: {} → {}", eventType, eventClass.getSimpleName());
    }

    /**
     * Register a legacy mapping (FQCN → class) for backward compatibility with existing events.
     * Only registers TYPE_TO_CLASS, not CLASS_TO_TYPE (we want new events to use logical names).
     *
     * @param legacyFqcn the legacy fully qualified class name
     * @param eventClass the event class
     */
    public static void registerLegacy(String legacyFqcn, Class<? extends DomainEvent> eventClass) {
        TYPE_TO_CLASS.put(legacyFqcn, eventClass);
        log.debug("Registered legacy event type: {} → {}", legacyFqcn, eventClass.getSimpleName());
    }

    /**
     * Get the event class for a given logical event type name or legacy FQCN.
     *
     * @param eventType the logical event type or legacy FQCN
     * @return the event class
     * @throws UnknownEventTypeException if event type is not registered
     */
    public static Class<? extends DomainEvent> getEventClass(String eventType) {
        Class<? extends DomainEvent> eventClass = TYPE_TO_CLASS.get(eventType);
        if (eventClass == null) {
            throw new UnknownEventTypeException(
                "Unknown event type: " + eventType + ". " +
                "Please register this event type in the appropriate EventTypeConfiguration."
            );
        }
        return eventClass;
    }

    /**
     * Get the logical event type name for a given event instance.
     *
     * @param event the event instance
     * @return the logical event type name
     * @throws UnknownEventTypeException if event class is not registered
     */
    public static String getEventType(DomainEvent event) {
        return getEventType(event.getClass());
    }

    /**
     * Get the logical event type name for a given event class.
     *
     * @param eventClass the event class
     * @return the logical event type name
     * @throws UnknownEventTypeException if event class is not registered
     */
    public static String getEventType(Class<? extends DomainEvent> eventClass) {
        String eventType = CLASS_TO_TYPE.get(eventClass);
        if (eventType == null) {
            throw new UnknownEventTypeException(
                "Unknown event class: " + eventClass.getName() + ". " +
                "Please register this event class in the appropriate EventTypeConfiguration."
            );
        }
        return eventType;
    }

    /**
     * Check if an event type is registered.
     *
     * @param eventType the logical event type or legacy FQCN
     * @return true if registered, false otherwise
     */
    public static boolean isRegistered(String eventType) {
        return TYPE_TO_CLASS.containsKey(eventType);
    }

    /**
     * Exception thrown when an unknown event type is encountered.
     */
    public static class UnknownEventTypeException extends RuntimeException {
        public UnknownEventTypeException(String message) {
            super(message);
        }
    }
}
