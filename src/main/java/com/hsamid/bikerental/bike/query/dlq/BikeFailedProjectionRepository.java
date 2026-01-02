package com.hsamid.bikerental.bike.query.dlq;

import com.hsamid.bikerental.common.messaging.dlq.DLQStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for bike context-specific failed projections.
 * Provides data access for the bike DLQ, enabling independent bike service deployment.
 */
@Repository
public interface BikeFailedProjectionRepository extends MongoRepository<BikeFailedProjection, String> {

    /**
     * Find a failed projection by event ID.
     */
    Optional<BikeFailedProjection> findByEventId(String eventId);

    /**
     * Find all failed projections with a specific status.
     */
    List<BikeFailedProjection> findByStatus(DLQStatus status);

    /**
     * Find all failed projections for a specific aggregate.
     */
    List<BikeFailedProjection> findByAggregateId(String aggregateId);

    /**
     * Count failed projections by status.
     */
    long countByStatus(DLQStatus status);
}
