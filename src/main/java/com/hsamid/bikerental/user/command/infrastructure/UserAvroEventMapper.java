package com.hsamid.bikerental.user.command.infrastructure;

import com.hsamid.bikerental.avro.EventMetadata;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.valueobjects.user.UserStatus;
import org.apache.avro.specific.SpecificRecord;
import org.springframework.stereotype.Component;

import java.time.ZoneId;

/**
 * Maps domain events (JSON format for PostgreSQL) to Avro events (binary format for Kafka).
 * <p>
 * This is the boundary between:
 * - Event Store (PostgreSQL JSONB) - Human-readable, queryable
 * - Event Streaming (Kafka Avro) - Efficient, schema-enforced
 * <p>
 * Pattern: Dual-format approach
 * - PostgreSQL stores events as JSON for querying and debugging
 * - Kafka streams events as Avro for efficiency and schema evolution
 */
@Component
public class UserAvroEventMapper {

    /**
     * Convert a domain event to its Avro representation.
     * Uses exhaustive pattern matching on sealed types for compile-time safety.
     *
     * @param domainEvent the domain event to convert
     * @return the Avro event
     * @throws IllegalArgumentException if event type is unknown
     */
    public SpecificRecord toAvro(DomainEvent domainEvent) {
        if (domainEvent instanceof com.hsamid.bikerental.user.command.domain.events.UserEvent userEvent) {
            return switch (userEvent) {
                case com.hsamid.bikerental.user.command.domain.events.UserRegisteredEvent e -> toAvro(e);
            };
        }

        throw new IllegalArgumentException(
                "Unknown event type for Avro conversion: " + domainEvent.getClass().getName()
        );
    }

    /**
     * Convert UserRegisteredEvent to Avro.
     */
    private com.hsamid.bikerental.avro.events.UserRegisteredEvent toAvro(
            com.hsamid.bikerental.user.command.domain.events.UserRegisteredEvent domain) {

        return com.hsamid.bikerental.avro.events.UserRegisteredEvent.newBuilder()
                .setMetadata(createMetadata(domain))
                .setUserId(domain.getUserId())
                .setFirstName(domain.getFirstName())
                .setLastName(domain.getLastName())
                .setEmail(domain.getEmail())
                .setPassword(domain.getPassword())
                .setStatus(mapUserStatus(domain.getStatus()))
                .build();
    }

    /**
     * Create Avro EventMetadata from domain event.
     * Includes correlationId and causationId for event chain tracking.
     */
    private EventMetadata createMetadata(DomainEvent event) {
        return EventMetadata.newBuilder()
                .setEventId(event.getEventId())
                .setAggregateId(event.getAggregateId())
                .setOccurredOn(toInstant(event.getOccurredOn()))
                .setEventVersion(event.getEventVersion())
                .setCorrelationId(event.getCorrelationId())
                .setCausationId(event.getCausationId())
                .setEventType(event.getEventType())
                .build();
    }

    /**
     * Map domain UserStatus to Avro UserStatus.
     */
    private com.hsamid.bikerental.avro.UserStatus mapUserStatus(UserStatus domain) {
        return com.hsamid.bikerental.avro.UserStatus.valueOf(domain.name());
    }

    /**
     * Convert LocalDateTime to Instant.
     * Avro's timestamp-millis logical type is automatically converted to java.time.Instant.
     */
    private java.time.Instant toInstant(java.time.LocalDateTime dateTime) {
        return dateTime
                .atZone(ZoneId.systemDefault())
                .toInstant();
    }

    // ============================================================================
    // OPTIONAL: Reverse mapping (Avro → Domain) for Kafka consumers
    // ============================================================================

    /**
     * Convert Avro event back to domain event.
     * Useful if you need to consume events from Kafka and reconstruct domain events.
     *
     * @param avroEvent the Avro event
     * @return the domain event
     */
    public DomainEvent toDomain(SpecificRecord avroEvent) {
        return switch (avroEvent) {
            case com.hsamid.bikerental.avro.events.UserRegisteredEvent e -> toDomain(e);
            default -> throw new IllegalArgumentException(
                    "Unknown Avro event type: " + avroEvent.getClass().getName()
            );
        };
    }

    /**
     * Convert Avro UserRegisteredEvent to domain.
     */
    private com.hsamid.bikerental.user.command.domain.events.UserRegisteredEvent toDomain(
            com.hsamid.bikerental.avro.events.UserRegisteredEvent avro) {

        EventMetadata metadata = avro.getMetadata();

        return new com.hsamid.bikerental.user.command.domain.events.UserRegisteredEvent(
                metadata.getEventId().toString(),
                avro.getUserId().toString(),
                avro.getFirstName().toString(),
                avro.getLastName().toString(),
                avro.getEmail().toString(),
                avro.getPassword().toString(),
                mapUserStatusToDomain(avro.getStatus()),
                toLocalDateTime(metadata.getOccurredOn()),
                metadata.getEventVersion(),
                metadata.getCorrelationId().toString(),
                metadata.getCausationId() != null ? metadata.getCausationId().toString() : null
        );
    }

    /**
     * Map Avro UserStatus to domain UserStatus.
     */
    private UserStatus mapUserStatusToDomain(com.hsamid.bikerental.avro.UserStatus avro) {
        return UserStatus.valueOf(avro.name());
    }

    /**
     * Convert Instant to LocalDateTime.
     * Avro's timestamp-millis logical type is automatically converted to java.time.Instant.
     */
    private java.time.LocalDateTime toLocalDateTime(java.time.Instant instant) {
        return java.time.LocalDateTime.ofInstant(
                instant,
                ZoneId.systemDefault()
        );
    }
}
