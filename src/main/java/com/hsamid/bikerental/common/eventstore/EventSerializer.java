package com.hsamid.bikerental.common.eventstore;

import com.hsamid.bikerental.common.domain.DomainEvent;

/**
 * Black box interface for event serialization.
 *
 * Defines the contract for converting domain events to/from storage format
 * without exposing implementation details (JSON, Avro, Protobuf, etc.).
 *
 * Design Principles (from CLAUDE.md):
 * - Implementation can be replaced without breaking EventStore
 * - EventStore doesn't know about field names or event structure
 * - Schema evolution is handled by the implementation
 * - Supports multiple serialization strategies (Avro, JSON, etc.)
 *
 * Black Box Guarantee:
 * - PostgresEventStore uses this interface, never calls DomainEvent getters directly
 * - Can swap Avro for Protobuf/JSON without changing EventStore
 * - Field renames in DomainEvent don't break EventStore
 */
public interface EventSerializer {

    /**
     * Serialize a domain event's payload to storage format.
     *
     * Extracts only the domain-specific data, excluding metadata
     * (eventId, aggregateId, occurredOn, etc.) which are stored in separate columns.
     *
     * Example:
     * - Input: BikeRegisteredEvent(bikeId="123", bikeType=MOUNTAIN, location=...)
     * - Output: Avro JSON {"bikeId":"123", "bikeType":"MOUNTAIN", "location":{...}}
     *
     * @param event the domain event to serialize
     * @return serialized event payload (format depends on implementation)
     * @throws SerializationException if serialization fails
     */
    String serializeEventPayload(DomainEvent event);

    /**
     * Deserialize event payload back to a domain event.
     *
     * Reconstructs the full event by combining stored payload with
     * metadata from the event store's columns.
     *
     * @param eventPayload the serialized event payload
     * @param eventType the logical event type (e.g., "bike.registered.v1")
     * @param eventId the event ID from event_store.event_id
     * @param aggregateId the aggregate ID from event_store.aggregate_id
     * @param occurredOn the timestamp from event_store.timestamp
     * @param eventVersion the version from event_store.event_version
     * @param correlationId the correlation ID from event_store.correlation_id (may be null)
     * @param causationId the causation ID from event_store.causation_id (may be null)
     * @return the reconstructed domain event
     * @throws DeserializationException if deserialization fails
     */
    DomainEvent deserializeEvent(
        String eventPayload,
        String eventType,
        String eventId,
        String aggregateId,
        java.time.LocalDateTime occurredOn,
        int eventVersion,
        String correlationId,
        String causationId
    );

    /**
     * Exception thrown when serialization fails.
     */
    class SerializationException extends RuntimeException {
        public SerializationException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Exception thrown when deserialization fails.
     */
    class DeserializationException extends RuntimeException {
        public DeserializationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
