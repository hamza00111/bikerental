package com.hsamid.bikerental.common.eventstore;

import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.domain.EventStore;
import com.hsamid.bikerental.common.domain.EventTypeRegistry;
import com.hsamid.bikerental.common.domain.exception.ConcurrencyException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.util.List;

/**
 * PostgreSQL implementation of EventStore.
 */
@Repository
public class PostgresEventStore implements EventStore<String> {
    private static final Logger log = LoggerFactory.getLogger(PostgresEventStore.class);

    private final JdbcTemplate jdbcTemplate;
    private final EventSerializer eventSerializer;
    private final EventTypeRegistry eventTypeRegistry;

    public PostgresEventStore(
            JdbcTemplate jdbcTemplate,
            EventSerializer eventSerializer,
            EventTypeRegistry eventTypeRegistry) {
        this.jdbcTemplate = jdbcTemplate;
        this.eventSerializer = eventSerializer;
        this.eventTypeRegistry = eventTypeRegistry;
    }

    @Override
    @Transactional
    public void saveEvents(String aggregateId, List<DomainEvent> events, long expectedVersion) {
        if (events.isEmpty()) {
            return;
        }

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

        long version = expectedVersion;
        for (DomainEvent event : events) {
            version++;
            saveEvent(aggregateId, event, version);
        }

        log.info("Saved {} events for aggregate {} at version {}", events.size(), aggregateId, version);
    }

    private void saveEvent(String aggregateId, DomainEvent event, long version) {
        try {
            String eventPayload = eventSerializer.serializeEventPayload(event);
            String aggregateType = event.getAggregateType();
            String eventType = eventTypeRegistry.getEventType(event);

            jdbcTemplate.update(
                    """
                            INSERT INTO event_store (
                                event_id, aggregate_id, aggregate_type, event_type,
                                event_version, event_data, timestamp, correlation_id, causation_id
                            ) VALUES (?::uuid, ?, ?, ?, ?, ?::jsonb, ?, ?, ?)
                            """,
                    event.getEventId(),
                    aggregateId,
                    aggregateType,
                    eventType,
                    version,
                    eventPayload,
                    event.getOccurredOn(),
                    event.getCorrelationId(),
                    event.getCausationId()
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
                SELECT event_id, aggregate_id, event_data, event_type,
                       timestamp, event_version, correlation_id, causation_id
                FROM event_store
                WHERE aggregate_id = ? AND event_version >= ?
                ORDER BY event_version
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
                    return rs.wasNull() ? null : version;
                },
                aggregateId
        );
    }

    private DomainEvent deserializeEvent(ResultSet rs) {
        try {
            String eventPayload = rs.getString("event_data");
            String eventType = rs.getString("event_type");
            String eventId = rs.getString("event_id");
            String aggregateId = rs.getString("aggregate_id");
            java.time.LocalDateTime occurredOn = rs.getTimestamp("timestamp").toLocalDateTime();
            int eventVersion = rs.getInt("event_version");
            String correlationId = rs.getString("correlation_id");
            String causationId = rs.getString("causation_id");

            return eventSerializer.deserializeEvent(
                    eventPayload,
                    eventType,
                    eventId,
                    aggregateId,
                    occurredOn,
                    eventVersion,
                    correlationId,
                    causationId
            );
        } catch (Exception e) {
            log.error("Failed to deserialize event", e);
            throw new RuntimeException("Failed to deserialize event", e);
        }
    }

    @Override
    public List<DomainEvent> getEventsByGlobalSequence(long fromSequence, long toSequence) {
        String sql = """
                SELECT event_id, aggregate_id, event_data, event_type,
                       timestamp, event_version, correlation_id, causation_id
                FROM event_store
                WHERE global_sequence >= ? AND global_sequence <= ?
                ORDER BY global_sequence
                """;

        List<DomainEvent> events = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> deserializeEvent(rs),
                fromSequence,
                toSequence
        );

        log.debug("Loaded {} events from global sequence {} to {}", events.size(), fromSequence, toSequence);
        return events;
    }

    @Override
    public long getLatestGlobalSequence() {
        String sql = "SELECT MAX(global_sequence) FROM event_store";
        return jdbcTemplate.query(
                sql,
                rs -> {
                    if (!rs.next()) {
                        return 0L;
                    }
                    long sequence = rs.getLong(1);
                    return rs.wasNull() ? 0L : sequence;
                }
        );
    }

    @Override
    public Long getGlobalSequenceByEventId(String eventId) {
        String sql = "SELECT global_sequence FROM event_store WHERE event_id = ?::uuid";
        return jdbcTemplate.query(
                sql,
                rs -> {
                    if (!rs.next()) {
                        return null;
                    }
                    long sequence = rs.getLong("global_sequence");
                    return rs.wasNull() ? null : sequence;
                },
                eventId
        );
    }
}
