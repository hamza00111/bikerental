package com.hsamid.bikerental.bike.query.monitoring;

import com.hsamid.bikerental.bike.query.dlq.BikeFailedProjection;
import com.hsamid.bikerental.bike.query.dlq.BikeFailedProjectionRepository;
import com.hsamid.bikerental.common.messaging.dlq.DLQStatus;
import com.hsamid.bikerental.common.monitoring.DLQHealthProvider;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Bike context implementation of DLQHealthProvider.
 * Provides health metrics for bike projection failures without coupling common module to bike context.
 */
@Component
public class BikeDLQHealthProvider implements DLQHealthProvider {

    private final BikeFailedProjectionRepository repository;
    private final MongoTemplate mongoTemplate;

    public BikeDLQHealthProvider(BikeFailedProjectionRepository repository,
                                MongoTemplate mongoTemplate) {
        this.repository = repository;
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public String getContextName() {
        return "bike";
    }

    @Override
    public long countByStatus(DLQStatus status) {
        return repository.countByStatus(status);
    }

    @Override
    public Optional<LocalDateTime> getOldestFailureTime(DLQStatus status) {
        Query query = new Query(Criteria.where("status").is(status))
                .with(Sort.by(Sort.Direction.ASC, "failedAt"))
                .limit(1);

        BikeFailedProjection oldest = mongoTemplate.findOne(query, BikeFailedProjection.class);
        return Optional.ofNullable(oldest).map(BikeFailedProjection::getFailedAt);
    }

    @Override
    public Optional<Long> getOldestPendingSequence() {
        Query query = new Query(Criteria.where("status").is(DLQStatus.PENDING)
                        .and("globalSequence").ne(null))
                .with(Sort.by(Sort.Direction.ASC, "globalSequence"))
                .limit(1);

        BikeFailedProjection oldest = mongoTemplate.findOne(query, BikeFailedProjection.class);
        return Optional.ofNullable(oldest).map(BikeFailedProjection::getGlobalSequence);
    }
}
