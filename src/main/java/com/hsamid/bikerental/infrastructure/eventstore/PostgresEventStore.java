package com.hsamid.bikerental.infrastructure.eventstore;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hsamid.bikerental.common.domain.DomainEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * PostgreSQL implementation of EventStore.
 * Uses JSONB for flexible event storage and proper indexing for fast queries.
 */
@Repository
public class PostgresEventStore implements EventStore {
    private static final Logger log = LoggerFactory.getLogger(PostgresEventStore.class);

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public PostgresEventStore(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void saveEvents(String aggregateId, List<DomainEvent> events, long expectedVersion) {
        if (events.isEmpty()) {
            return;
        }

        // Check for concurrency conflicts
        Long currentVersion = getCurrentVersion(aggregateId);

        if (currentVersion == null && expectedVersion != -1) {
            throw new ConcurrencyException(
                "Aggregate " + aggregateId + " does not exist, but expectedVersion was " + expectedVersion
            );
        }

        if (currentVersion != null && !currentVersion.equals(expectedVersion)) {
            throw new ConcurrencyException(
                "Concurrency conflict for aggregate " + aggregateId +
                ". Expected version: " + expectedVersion +
                ", actual version: " + currentVersion
            );
        }

        // Save each event
        long version = expectedVersion;
        for (DomainEvent event : events) {
            version++;
            saveEvent(aggregateId, event, version);
        }

        log.info("Saved {} events for aggregate {} at version {}", events.size(), aggregateId, version);
    }

    private void saveEvent(String aggregateId, DomainEvent event, long version) {
        try {
            String eventData = objectMapper.writeValueAsString(event);
            String aggregateType = extractAggregateType(aggregateId);

            jdbcTemplate.update(
                """
                INSERT INTO event_store (
                    event_id, aggregate_id, aggregate_type, event_type,
                    event_version, event_data, timestamp
                ) VALUES (?::uuid, ?, ?, ?, ?, ?::jsonb, ?)
                """,
                event.getEventId(),
                aggregateId,
                aggregateType,
                event.getEventType(),
                version,
                eventData,
                event.getOccurredOn()
            );
        } catch (Exception e) {
            log.error("Failed to save event for aggregate {}", aggregateId, e);
            throw new RuntimeException("Failed to save event", e);
        }
    }

    @Override
    public List<DomainEvent> getEventsForAggregate(String aggregateId) {
        return getEventsForAggregate(aggregateId, 0);
    }

    @Override
    public List<DomainEvent> getEventsForAggregate(String aggregateId, long fromVersion) {
        String sql = """
            SELECT event_data, event_type
            FROM event_store
            WHERE aggregate_id = ? AND event_version >= ?
            ORDER BY event_version ASC
            """;

        List<DomainEvent> events = jdbcTemplate.query(
            sql,
            (rs, rowNum) -> deserializeEvent(rs),
            aggregateId,
            fromVersion
        );

        log.debug("Loaded {} events for aggregate {} from version {}", events.size(), aggregateId, fromVersion);
        return events;
    }

    private Long getCurrentVersion(String aggregateId) {
        String sql = "SELECT MAX(event_version) FROM event_store WHERE aggregate_id = ?";
        return jdbcTemplate.query(
            sql,
            rs -> {
                if (!rs.next()) {
                    return null;
                }
                long version = rs.getLong(1);
                // IMPORTANT: rs.getLong() returns 0 for NULL values
                // We need to check wasNull() to distinguish between actual 0 and NULL
                return rs.wasNull() ? null : version;
            },
            aggregateId
        );
    }

    private DomainEvent deserializeEvent(ResultSet rs) throws SQLException {
        try {
            String eventData = rs.getString("event_data");
            String eventType = rs.getString("event_type");

            // Load the event class dynamically
            Class<?> eventClass = Class.forName("com.hsamid.bikerental.command.bike.domain." + eventType);
            return (DomainEvent) objectMapper.readValue(eventData, eventClass);
        } catch (Exception e) {
            log.error("Failed to deserialize event", e);
            throw new RuntimeException("Failed to deserialize event", e);
        }
    }

    private String extractAggregateType(String aggregateId) {
        // Simple heuristic: assume aggregate ID is prefixed with type
        // e.g., "bike-123" -> "Bike"
        if (aggregateId.contains("-")) {
            String prefix = aggregateId.substring(0, aggregateId.indexOf("-"));
            return prefix.substring(0, 1).toUpperCase() + prefix.substring(1);
        }
        return "Unknown";
    }
}
