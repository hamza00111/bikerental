package com.hsamid.bikerental.user.command.infrastructure.eventmapper;

import com.hsamid.bikerental.avro.EventMetadata;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.valueobjects.user.UserRole;
import com.hsamid.bikerental.common.valueobjects.user.UserStatus;
import com.hsamid.bikerental.user.command.domain.events.*;
import org.apache.avro.specific.SpecificRecord;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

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

    private final com.hsamid.bikerental.common.domain.EventTypeRegistry eventTypeRegistry;

    public UserAvroEventMapper(com.hsamid.bikerental.common.domain.EventTypeRegistry eventTypeRegistry) {
        this.eventTypeRegistry = eventTypeRegistry;
    }

    /**
     * Convert a domain event to its Avro representation.
     * Uses exhaustive pattern matching on sealed types for compile-time safety.
     *
     * @param userEvent the domain event to convert
     * @return the Avro event
     * @throws IllegalArgumentException if event type is unknown
     */
    public SpecificRecord toAvro(UserEvent userEvent) {
        return switch (userEvent) {
            case UserRegisteredEvent e -> toAvro(e);
            case UserEmailVerifiedEvent e -> toAvro(e);
            case VerificationEmailSentEvent e -> toAvro(e);
            case VerificationTokenGeneratedEvent e -> toAvro(e);
        };
    }

    /**
     * Convert UserRegisteredEvent to Avro.
     */
    private com.hsamid.bikerental.avro.events.UserRegisteredEvent toAvro(
            UserRegisteredEvent domain) {

        return com.hsamid.bikerental.avro.events.UserRegisteredEvent.newBuilder()
                .setMetadata(createMetadata(domain))
                .setUserId(domain.getUserId())
                .setFirstName(domain.getFirstName())
                .setLastName(domain.getLastName())
                .setEmail(domain.getEmail())
                .setStatus(mapUserStatus(domain.getStatus()))
                .setRoles(mapUserRoles(domain.getRoles()))
                .setRegisteredAt(toInstant(domain.getRegisteredAt()))
                .build();
    }

    /**
     * Convert VerificationTokenGeneratedEvent to Avro.
     */
    private com.hsamid.bikerental.avro.events.VerificationTokenGeneratedEvent toAvro(
            VerificationTokenGeneratedEvent domain) {

        return com.hsamid.bikerental.avro.events.VerificationTokenGeneratedEvent.newBuilder()
                .setMetadata(createMetadata(domain))
                .setUserId(domain.getUserId())
                .setToken(domain.getToken())
                .setExpiresAt(toInstant(domain.getExpiresAt()))
                .build();
    }

    /**
     * Convert UserEmailVerifiedEvent to Avro.
     */
    private com.hsamid.bikerental.avro.events.UserEmailVerifiedEvent toAvro(
            UserEmailVerifiedEvent domain) {

        return com.hsamid.bikerental.avro.events.UserEmailVerifiedEvent.newBuilder()
                .setMetadata(createMetadata(domain))
                .setUserId(domain.getUserId())
                .setVerifiedAt(toInstant(domain.getVerifiedAt()))
                .build();
    }

    /**
     * Convert VerificationEmailSentEvent to Avro.
     */
    private com.hsamid.bikerental.avro.events.VerificationEmailSentEvent toAvro(
            VerificationEmailSentEvent domain) {

        return com.hsamid.bikerental.avro.events.VerificationEmailSentEvent.newBuilder()
                .setMetadata(createMetadata(domain))
                .setUserId(domain.getUserId())
                .setEmail(domain.getEmail())
                .setSentAt(toInstant(domain.getSentAt()))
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
                .setEventType(eventTypeRegistry.getEventType(event))
                .build();
    }

    /**
     * Map domain UserStatus to Avro UserStatus.
     */
    private com.hsamid.bikerental.avro.UserStatus mapUserStatus(UserStatus domain) {
        return com.hsamid.bikerental.avro.UserStatus.valueOf(domain.name());
    }

    /**
     * Map domain UserRole list to Avro UserRole list.
     */
    private List<com.hsamid.bikerental.avro.UserRole> mapUserRoles(List<UserRole> domainRoles) {
        return domainRoles.stream()
                .map(role -> com.hsamid.bikerental.avro.UserRole.valueOf(role.name()))
                .toList();
    }

    /**
     * Convert LocalDateTime to Instant.
     * Avro's timestamp-millis logical type is automatically converted to java.time.Instant.
     */
    private Instant toInstant(LocalDateTime dateTime) {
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
            case com.hsamid.bikerental.avro.events.VerificationTokenGeneratedEvent e -> toDomain(e);
            case com.hsamid.bikerental.avro.events.UserEmailVerifiedEvent e -> toDomain(e);
            case com.hsamid.bikerental.avro.events.VerificationEmailSentEvent e -> toDomain(e);
            default -> throw new IllegalArgumentException(
                    "Unknown Avro event type: " + avroEvent.getClass().getName()
            );
        };
    }

    /**
     * Convert Avro UserRegisteredEvent to domain.
     */
    private UserRegisteredEvent toDomain(
            com.hsamid.bikerental.avro.events.UserRegisteredEvent avro) {

        EventMetadata metadata = avro.getMetadata();

        return new UserRegisteredEvent(
                metadata.getEventId(),
                avro.getUserId(),
                avro.getFirstName(),
                avro.getLastName(),
                avro.getEmail(),
                mapUserStatusToDomain(avro.getStatus()),
                toLocalDateTime(metadata.getOccurredOn()),
                metadata.getEventVersion(),
                metadata.getCorrelationId(),
                metadata.getCausationId(),
                avro.getRegisteredAt() != null ? toLocalDateTime(avro.getRegisteredAt()) : null,
                avro.getRoles().stream()
                        .map(role -> UserRole.valueOf(role.name()))
                        .toList()
        );
    }

    /**
     * Convert Avro VerificationTokenGeneratedEvent to domain.
     */
    private VerificationTokenGeneratedEvent toDomain(
            com.hsamid.bikerental.avro.events.VerificationTokenGeneratedEvent avro) {

        EventMetadata metadata = avro.getMetadata();

        return new VerificationTokenGeneratedEvent(
                metadata.getEventId(),
                avro.getUserId(),
                avro.getToken(),
                toLocalDateTime(avro.getExpiresAt()),
                toLocalDateTime(metadata.getOccurredOn()),
                metadata.getEventVersion(),
                metadata.getCorrelationId(),
                metadata.getCausationId() != null ? metadata.getCausationId() : null
        );
    }

    /**
     * Convert Avro UserEmailVerifiedEvent to domain.
     */
    private UserEmailVerifiedEvent toDomain(
            com.hsamid.bikerental.avro.events.UserEmailVerifiedEvent avro) {

        EventMetadata metadata = avro.getMetadata();

        return new UserEmailVerifiedEvent(
                metadata.getEventId(),
                avro.getUserId(),
                toLocalDateTime(avro.getVerifiedAt()),
                toLocalDateTime(metadata.getOccurredOn()),
                metadata.getEventVersion(),
                metadata.getCorrelationId(),
                metadata.getCausationId() != null ? metadata.getCausationId() : null
        );
    }

    /**
     * Convert Avro VerificationEmailSentEvent to domain.
     */
    private VerificationEmailSentEvent toDomain(
            com.hsamid.bikerental.avro.events.VerificationEmailSentEvent avro) {

        EventMetadata metadata = avro.getMetadata();

        return new VerificationEmailSentEvent(
                metadata.getEventId(),
                avro.getUserId(),
                avro.getEmail(),
                toLocalDateTime(avro.getSentAt()),
                toLocalDateTime(metadata.getOccurredOn()),
                metadata.getEventVersion(),
                metadata.getCorrelationId(),
                metadata.getCausationId() != null ? metadata.getCausationId() : null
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
    private LocalDateTime toLocalDateTime(Instant instant) {
        return LocalDateTime.ofInstant(
                instant,
                ZoneId.systemDefault()
        );
    }
}
