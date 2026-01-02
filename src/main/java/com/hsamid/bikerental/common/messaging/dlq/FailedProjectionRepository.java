package com.hsamid.bikerental.common.messaging.dlq;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for managing failed projections in the Dead Letter Queue.
 * Provides queries for monitoring, retry, and administrative operations.
 */
@Repository
public interface FailedProjectionRepository extends MongoRepository<FailedProjection, String> {

    /**
     * Find all failed projections by status.
     *
     * @param status The DLQ status to filter by
     * @return List of failed projections with the specified status
     */
    List<FailedProjection> findByStatus(DLQStatus status);

    /**
     * Find all failed projections by status with pagination.
     *
     * @param status   The DLQ status to filter by
     * @param pageable Pagination information
     * @return Page of failed projections
     */
    Page<FailedProjection> findByStatus(DLQStatus status, Pageable pageable);

    /**
     * Find failed projections within a global sequence range.
     *
     * @param fromSequence Start of range (inclusive)
     * @param toSequence   End of range (inclusive)
     * @return List of failed projections in the specified range
     */
    List<FailedProjection> findByGlobalSequenceBetween(Long fromSequence, Long toSequence);

    /**
     * Find all failed projections for a specific event ID.
     * Multiple entries can exist if multiple handlers failed for the same event.
     *
     * @param eventId The event identifier
     * @return List of failed projections for the specified event
     */
    List<FailedProjection> findByEventId(String eventId);

    /**
     * Find failed projection by event ID and handler name (unique combination).
     *
     * @param eventId The event identifier
     * @param handlerName The handler class name
     * @return Optional containing the failed projection if found
     */
    Optional<FailedProjection> findByEventIdAndHandlerName(String eventId, String handlerName);

    /**
     * Count failed projections by status.
     *
     * @param status The DLQ status
     * @return Count of failed projections with the specified status
     */
    long countByStatus(DLQStatus status);

    /**
     * Find the oldest failed projection by status (earliest failedAt timestamp).
     *
     * @param status The DLQ status
     * @return Optional containing the oldest failed projection if found
     */
    Optional<FailedProjection> findFirstByStatusOrderByFailedAtAsc(DLQStatus status);

    /**
     * Find the failed projection with the minimum global sequence for a given status.
     *
     * @param status The DLQ status
     * @return Optional containing the failed projection with the minimum global sequence
     */
    Optional<FailedProjection> findFirstByStatusOrderByGlobalSequenceAsc(DLQStatus status);

    /**
     * Delete failed projections resolved or abandoned before a certain date.
     * Used for DLQ cleanup (e.g., after 7 days retention period).
     *
     * @param resolvedBefore Delete entries resolved before this date
     */
    void deleteByStatusInAndResolvedAtBefore(List<DLQStatus> statuses, LocalDateTime resolvedBefore);

    /**
     * Find all failed projections with pagination and sorting.
     *
     * @param pageable Pagination and sorting information
     * @return Page of failed projections
     */
    Page<FailedProjection> findAll(Pageable pageable);
}
