package com.hsamid.bikerental.bike.command.infrastructure.messaging;

import com.hsamid.bikerental.avro.EventMetadata;
import com.hsamid.bikerental.avro.Location;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.valueobjects.Money;
import com.hsamid.bikerental.common.valueobjects.bike.BikeType;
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
public class BikeAvroEventMapper {

    private final com.hsamid.bikerental.common.domain.EventTypeRegistry eventTypeRegistry;

    public BikeAvroEventMapper(com.hsamid.bikerental.common.domain.EventTypeRegistry eventTypeRegistry) {
        this.eventTypeRegistry = eventTypeRegistry;
    }

    /**
     * Convert a domain event to its Avro representation.
     * Uses exhaustive pattern matching on sealed types for compile-time safety.
     *
     * @param domainEvent the domain event to convert
     * @return the Avro event
     * @throws IllegalArgumentException if event type is unknown
     */
    public SpecificRecord toAvro(DomainEvent domainEvent) {
        if (domainEvent instanceof com.hsamid.bikerental.bike.command.domain.events.BikeEvent bikeEvent) {
            return switch (bikeEvent) {
                case com.hsamid.bikerental.bike.command.domain.events.BikeRegisteredEvent e -> toAvro(e);
                case com.hsamid.bikerental.bike.command.domain.events.BikeMarkedForMaintenanceEvent e -> toAvro(e);
                case com.hsamid.bikerental.bike.command.domain.events.BikeMaintenanceCompletedEvent e -> toAvro(e);
                case com.hsamid.bikerental.bike.command.domain.events.BikeRetiredEvent e -> toAvro(e);
                case com.hsamid.bikerental.bike.command.domain.events.BikeLocationUpdatedEvent e -> toAvro(e);
                case com.hsamid.bikerental.bike.command.domain.events.BikeDetailsUpdatedEvent e -> toAvro(e);
                case com.hsamid.bikerental.bike.command.domain.events.BikePricingUpdatedEvent e -> toAvro(e);
            };
        }

        throw new IllegalArgumentException(
                "Unknown event type for Avro conversion: " + domainEvent.getClass().getName()
        );
    }

    /**
     * Convert BikeRegisteredEvent to Avro.
     */
    private com.hsamid.bikerental.avro.events.BikeRegisteredEvent toAvro(
            com.hsamid.bikerental.bike.command.domain.events.BikeRegisteredEvent domain) {

        return com.hsamid.bikerental.avro.events.BikeRegisteredEvent.newBuilder()
                .setMetadata(createMetadata(domain))
                .setBikeId(domain.getBikeId())
                .setBikeType(mapBikeType(domain.getBikeType()))
                .setLocation(mapLocation(domain.getLocation()))
                .setModel(domain.getModel())
                .setDescription(domain.getDescription())
                .setPricePerHour(mapMoney(domain.getPricePerHour()))
                .setPricePerDay(mapMoney(domain.getPricePerDay()))
                .setImageUrl(domain.getImageUrl())
                .build();
    }

    /**
     * Convert BikeMarkedForMaintenanceEvent to Avro.
     */
    private com.hsamid.bikerental.avro.events.BikeMarkedForMaintenanceEvent toAvro(
            com.hsamid.bikerental.bike.command.domain.events.BikeMarkedForMaintenanceEvent domain) {

        return com.hsamid.bikerental.avro.events.BikeMarkedForMaintenanceEvent.newBuilder()
                .setMetadata(createMetadata(domain))
                .setBikeId(domain.getBikeId())
                .build();
    }

    /**
     * Convert BikeMaintenanceCompletedEvent to Avro.
     */
    private com.hsamid.bikerental.avro.events.BikeMaintenanceCompletedEvent toAvro(
            com.hsamid.bikerental.bike.command.domain.events.BikeMaintenanceCompletedEvent domain) {

        return com.hsamid.bikerental.avro.events.BikeMaintenanceCompletedEvent.newBuilder()
                .setMetadata(createMetadata(domain))
                .setBikeId(domain.getBikeId())
                .build();
    }

    /**
     * Convert BikeRetiredEvent to Avro.
     */
    private com.hsamid.bikerental.avro.events.BikeRetiredEvent toAvro(
            com.hsamid.bikerental.bike.command.domain.events.BikeRetiredEvent domain) {

        return com.hsamid.bikerental.avro.events.BikeRetiredEvent.newBuilder()
                .setMetadata(createMetadata(domain))
                .setBikeId(domain.getBikeId())
                .build();
    }

    private com.hsamid.bikerental.avro.events.BikeLocationUpdatedEvent toAvro(
            com.hsamid.bikerental.bike.command.domain.events.BikeLocationUpdatedEvent domain
    ) {
        return com.hsamid.bikerental.avro.events.BikeLocationUpdatedEvent.newBuilder()
                .setMetadata(createMetadata(domain))
                .setBikeId(domain.getBikeId())
                .setNewLocation(mapLocation(domain.getNewLocation()))
                .build();
    }

    private com.hsamid.bikerental.avro.events.BikeDetailsUpdatedEvent toAvro(
            com.hsamid.bikerental.bike.command.domain.events.BikeDetailsUpdatedEvent domain
    ) {
        return com.hsamid.bikerental.avro.events.BikeDetailsUpdatedEvent.newBuilder()
                .setMetadata(createMetadata(domain))
                .setBikeId(domain.getBikeId())
                .setModel(domain.getModel())
                .setDescription(domain.getDescription())
                .setImageUrl(domain.getImageUrl())
                .build();
    }

    private com.hsamid.bikerental.avro.events.BikePricingUpdatedEvent toAvro(
            com.hsamid.bikerental.bike.command.domain.events.BikePricingUpdatedEvent domain
    ) {
        return com.hsamid.bikerental.avro.events.BikePricingUpdatedEvent.newBuilder()
                .setMetadata(createMetadata(domain))
                .setBikeId(domain.getBikeId())
                .setPricePerHour(mapMoney(domain.getPricePerHour()))
                .setPricePerDay(mapMoney(domain.getPricePerDay()))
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
     * Map domain BikeType to Avro BikeType.
     */
    private com.hsamid.bikerental.avro.BikeType mapBikeType(
            BikeType domain) {

        return com.hsamid.bikerental.avro.BikeType.valueOf(domain.name());
    }

    /**
     * Map domain Location to Avro Location.
     */
    private Location mapLocation(
            com.hsamid.bikerental.common.valueobjects.bike.Location domain) {

        return Location.newBuilder()
                .setLatitude(domain.latitude())
                .setLongitude(domain.longitude())
                .build();
    }

    /**
     * Map domain Money to Avro Money.
     */
    private com.hsamid.bikerental.avro.Money mapMoney(
            com.hsamid.bikerental.common.valueobjects.Money domain) {

        return com.hsamid.bikerental.avro.Money.newBuilder()
                .setAmount(domain.amount())
                .setCurrency(domain.currency())
                .build();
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
            case com.hsamid.bikerental.avro.events.BikeRegisteredEvent e -> toDomain(e);
            case com.hsamid.bikerental.avro.events.BikeLocationUpdatedEvent e -> toDomain(e);
            case com.hsamid.bikerental.avro.events.BikeMarkedForMaintenanceEvent e -> toDomain(e);
            case com.hsamid.bikerental.avro.events.BikeMaintenanceCompletedEvent e -> toDomain(e);
            case com.hsamid.bikerental.avro.events.BikeRetiredEvent e -> toDomain(e);
            default -> throw new IllegalArgumentException(
                    "Unknown Avro event type: " + avroEvent.getClass().getName()
            );
        };
    }

    /**
     * Convert Avro BikeRegisteredEvent to domain.
     */
    private com.hsamid.bikerental.bike.command.domain.events.BikeRegisteredEvent toDomain(
            com.hsamid.bikerental.avro.events.BikeRegisteredEvent avro) {

        EventMetadata metadata = avro.getMetadata();

        return new com.hsamid.bikerental.bike.command.domain.events.BikeRegisteredEvent(
                metadata.getEventId(),
                avro.getBikeId(),
                mapBikeTypeToDomain(avro.getBikeType()),
                mapLocationToDomain(avro.getLocation()),
                avro.getModel(),
                avro.getDescription(),
                mapMoneyToDomain(avro.getPricePerHour()),
                mapMoneyToDomain(avro.getPricePerDay()),
                avro.getImageUrl() != null ? avro.getImageUrl() : null,
                toLocalDateTime(metadata.getOccurredOn()),
                metadata.getEventVersion(),
                metadata.getCorrelationId(),
                metadata.getCausationId() != null ? metadata.getCausationId() : null
        );
    }

    /**
     * Convert Avro BikeLocationUpdatedEvent to domain.
     */
    private com.hsamid.bikerental.bike.command.domain.events.BikeLocationUpdatedEvent toDomain(
            com.hsamid.bikerental.avro.events.BikeLocationUpdatedEvent avro) {

        EventMetadata metadata = avro.getMetadata();
        com.hsamid.bikerental.avro.Location newLocation = avro.getNewLocation();

        return new com.hsamid.bikerental.bike.command.domain.events.BikeLocationUpdatedEvent(
                metadata.getEventId(),
                avro.getBikeId(),
                toLocalDateTime(metadata.getOccurredOn()),
                metadata.getEventVersion(),
                metadata.getCorrelationId(),
                metadata.getCausationId() != null ? metadata.getCausationId() : null,
                newLocation.getLongitude(),
                newLocation.getLatitude()
        );
    }

    /**
     * Convert Avro BikeMarkedForMaintenanceEvent to domain.
     */
    private com.hsamid.bikerental.bike.command.domain.events.BikeMarkedForMaintenanceEvent toDomain(
            com.hsamid.bikerental.avro.events.BikeMarkedForMaintenanceEvent avro) {

        EventMetadata metadata = avro.getMetadata();

        return new com.hsamid.bikerental.bike.command.domain.events.BikeMarkedForMaintenanceEvent(
                metadata.getEventId(),
                avro.getBikeId(),
                toLocalDateTime(metadata.getOccurredOn()),
                metadata.getEventVersion(),
                metadata.getCorrelationId(),
                metadata.getCausationId() != null ? metadata.getCausationId() : null
        );
    }

    /**
     * Convert Avro BikeMaintenanceCompletedEvent to domain.
     */
    private com.hsamid.bikerental.bike.command.domain.events.BikeMaintenanceCompletedEvent toDomain(
            com.hsamid.bikerental.avro.events.BikeMaintenanceCompletedEvent avro) {

        EventMetadata metadata = avro.getMetadata();

        return new com.hsamid.bikerental.bike.command.domain.events.BikeMaintenanceCompletedEvent(
                metadata.getEventId(),
                avro.getBikeId(),
                toLocalDateTime(metadata.getOccurredOn()),
                metadata.getEventVersion(),
                metadata.getCorrelationId(),
                metadata.getCausationId() != null ? metadata.getCausationId() : null
        );
    }

    /**
     * Convert Avro BikeRetiredEvent to domain.
     */
    private com.hsamid.bikerental.bike.command.domain.events.BikeRetiredEvent toDomain(
            com.hsamid.bikerental.avro.events.BikeRetiredEvent avro) {

        EventMetadata metadata = avro.getMetadata();

        return new com.hsamid.bikerental.bike.command.domain.events.BikeRetiredEvent(
                metadata.getEventId(),
                avro.getBikeId(),
                toLocalDateTime(metadata.getOccurredOn()),
                metadata.getEventVersion(),
                metadata.getCorrelationId(),
                metadata.getCausationId() != null ? metadata.getCausationId() : null
        );
    }

    /**
     * Map Avro BikeType to domain BikeType.
     */
    private BikeType mapBikeTypeToDomain(
            com.hsamid.bikerental.avro.BikeType avro) {

        return BikeType.valueOf(avro.name());
    }

    /**
     * Map Avro Location to domain Location.
     */
    private com.hsamid.bikerental.common.valueobjects.bike.Location mapLocationToDomain(
            Location avro) {

        return new com.hsamid.bikerental.common.valueobjects.bike.Location(
                avro.getLongitude(), avro.getLatitude()
        );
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

    private Money mapMoneyToDomain(com.hsamid.bikerental.avro.Money money) {
        return Money.of(money.getAmount(), money.getCurrency());
    }
}
