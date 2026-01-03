package com.hsamid.bikerental.common.eventstore;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hsamid.bikerental.bike.command.domain.events.BikeEvent;
import com.hsamid.bikerental.bike.command.infrastructure.messaging.BikeAvroEventMapper;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.domain.EventTypeRegistry;
import com.hsamid.bikerental.user.command.domain.events.UserEvent;
import com.hsamid.bikerental.user.command.infrastructure.eventmapper.UserAvroEventMapper;
import org.apache.avro.specific.SpecificRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Avro-based implementation of EventSerializer.
 */
@Component
public class AvroEventSerializer implements EventSerializer {
    private static final Logger log = LoggerFactory.getLogger(AvroEventSerializer.class);

    private final BikeAvroEventMapper bikeMapper;
    private final UserAvroEventMapper userMapper;
    private final ObjectMapper objectMapper;
    private final EventTypeRegistry eventTypeRegistry;

    public AvroEventSerializer(
            BikeAvroEventMapper bikeMapper,
            UserAvroEventMapper userMapper,
            ObjectMapper objectMapper,
            EventTypeRegistry eventTypeRegistry) {
        this.bikeMapper = bikeMapper;
        this.userMapper = userMapper;
        this.objectMapper = objectMapper;
        this.eventTypeRegistry = eventTypeRegistry;
    }

    /**
     * Serialize domain event to Avro JSON.
     *
     * Strategy:
     * 1. Convert domain event → Avro SpecificRecord (using existing mappers)
     * 2. Avro record already separates metadata from payload
     * 3. Extract payload fields only (exclude metadata)
     * 4. Serialize to JSON for PostgreSQL JSONB storage
     */
    @Override
    public String serializeEventPayload(DomainEvent event) {
        try {
            SpecificRecord avroEvent = toAvroRecord(event);

            return extractPayloadAsJson(avroEvent);

        } catch (Exception e) {
            log.error("Failed to serialize event: {}", event.getClass().getName(), e);
            throw new SerializationException(
                    "Failed to serialize event: " + event.getClass().getName(), e
            );
        }
    }

    /**
     * Deserialize Avro JSON back to domain event.
     *
     * Strategy:
     * 1. Reconstruct Avro record from stored JSON payload + metadata columns
     * 2. Convert Avro record → domain event (using existing mappers)
     */
    @Override
    public DomainEvent deserializeEvent(
            String eventPayload,
            String eventType,
            String eventId,
            String aggregateId,
            java.time.LocalDateTime occurredOn,
            int eventVersion,
            String correlationId,
            String causationId) {

        try {
            // Get the Avro event class from registry
            Class<? extends DomainEvent> domainEventClass = eventTypeRegistry.getEventClass(eventType);

            // Reconstruct full Avro record by combining payload + metadata
            SpecificRecord avroEvent = reconstructAvroRecord(
                    eventPayload,
                    eventType,
                    eventId,
                    aggregateId,
                    occurredOn,
                    eventVersion,
                    correlationId,
                    causationId,
                    domainEventClass
            );

            // Convert Avro → domain event (delegates to existing mappers)
            return fromAvroRecord(avroEvent);

        } catch (Exception e) {
            log.error("Failed to deserialize event type: {}", eventType, e);
            throw new DeserializationException(
                    "Failed to deserialize event type: " + eventType, e
            );
        }
    }

    // ============================================================================
    // Private Helper Methods
    // ============================================================================

    /**
     * Convert domain event to Avro record using existing mappers.
     * This is the black box boundary - delegates to Avro mappers.
     */
    private SpecificRecord toAvroRecord(DomainEvent event) {
        return switch (event) {
            case BikeEvent bikeEvent -> bikeMapper.toAvro(bikeEvent);
            case UserEvent userEvent -> userMapper.toAvro(userEvent);
            default -> throw new IllegalArgumentException(
                    "Unknown event type for Avro conversion: " + event.getClass().getName()
            );
        };
    }

    /**
     * Convert Avro record back to domain event using existing mappers.
     * This is the black box boundary - delegates to Avro mappers.
     */
    private DomainEvent fromAvroRecord(SpecificRecord avroEvent) {
        // Try bike mapper first
        try {
            return bikeMapper.toDomain(avroEvent);
        } catch (IllegalArgumentException e) {
            // Not a bike event, try user mapper
            return userMapper.toDomain(avroEvent);
        }
    }

    /**
     * Extract payload fields from Avro record (excluding metadata).
     *
     * Avro event structure:
     * {
     *   "metadata": { eventId, aggregateId, occurredOn, ... },
     *   "bikeId": "123",
     *   "bikeType": "MOUNTAIN",
     *   ...
     * }
     *
     * We want only: { "bikeId": "123", "bikeType": "MOUNTAIN", ... }
     */
    private String extractPayloadAsJson(SpecificRecord avroEvent) throws JsonProcessingException {
        String fullJson = avroEvent.toString();

        var jsonNode = objectMapper.readTree(fullJson);
        if (jsonNode.isObject()) {
            ((com.fasterxml.jackson.databind.node.ObjectNode) jsonNode).remove("metadata");
        }

        return objectMapper.writeValueAsString(jsonNode);
    }

    /**
     * Reconstruct Avro record from stored payload + metadata columns.
     *
     * This is the inverse of extractPayloadAsJson():
     * - Read payload JSON from event_data column
     * - Read metadata from separate columns (event_id, aggregate_id, etc.)
     * - Combine into full Avro record
     * - Deserialize to Avro SpecificRecord
     */
    private SpecificRecord reconstructAvroRecord(
            String eventPayload,
            String eventType,
            String eventId,
            String aggregateId,
            java.time.LocalDateTime occurredOn,
            int eventVersion,
            String correlationId,
            String causationId,
            Class<? extends DomainEvent> domainEventClass) throws JsonProcessingException {

        // Parse the stored payload JSON
        var payloadNode = objectMapper.readTree(eventPayload);

        // Create metadata JSON
        var metadataNode = objectMapper.createObjectNode();
        metadataNode.put("eventId", eventId);
        metadataNode.put("aggregateId", aggregateId);
        metadataNode.put("occurredOn", occurredOn.atZone(java.time.ZoneId.systemDefault())
                .toInstant().toEpochMilli());
        metadataNode.put("eventVersion", eventVersion);
        metadataNode.put("correlationId", correlationId);
        metadataNode.put("causationId", causationId);
        metadataNode.put("eventType", eventType);

        // Combine: { "metadata": {...}, ...payload fields }
        if (payloadNode.isObject()) {
            ((com.fasterxml.jackson.databind.node.ObjectNode) payloadNode).set("metadata", metadataNode);
        }

        String fullJson = objectMapper.writeValueAsString(payloadNode);

        // Deserialize JSON to Avro SpecificRecord
        // We need to get the Avro class name from the domain event class
        Class<? extends SpecificRecord> avroClass = getAvroClassForDomainEvent(domainEventClass);

        return objectMapper.readValue(fullJson, avroClass);
    }

    /**
     * Map domain event class to corresponding Avro class.
     * This is temporary - could be improved with a registry.
     */
    @SuppressWarnings("unchecked")
    private Class<? extends SpecificRecord> getAvroClassForDomainEvent(
            Class<? extends DomainEvent> domainEventClass) {

        String domainClassName = domainEventClass.getSimpleName();
        String avroClassName = "com.hsamid.bikerental.avro.events." + domainClassName;

        try {
            return (Class<? extends SpecificRecord>) Class.forName(avroClassName);
        } catch (ClassNotFoundException e) {
            throw new IllegalArgumentException(
                    "No Avro class found for domain event: " + domainClassName, e
            );
        }
    }
}
