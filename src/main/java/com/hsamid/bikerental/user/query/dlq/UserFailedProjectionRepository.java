package com.hsamid.bikerental.user.query.dlq;

import com.hsamid.bikerental.common.messaging.dlq.DLQStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for user context-specific failed projections.
 * Provides data access for the user DLQ, enabling independent user service deployment.
 */
@Repository
public interface UserFailedProjectionRepository extends MongoRepository<UserFailedProjection, String> {

    /**
     * Find a failed projection by event ID.
     */
    Optional<UserFailedProjection> findByEventId(String eventId);

    /**
     * Find all failed projections with a specific status.
     */
    List<UserFailedProjection> findByStatus(DLQStatus status);

    /**
     * Find all failed projections for a specific aggregate.
     */
    List<UserFailedProjection> findByAggregateId(String aggregateId);

    /**
     * Count failed projections by status.
     */
    long countByStatus(DLQStatus status);
}
