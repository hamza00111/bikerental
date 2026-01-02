package com.hsamid.bikerental.user.query.monitoring;

import com.hsamid.bikerental.common.messaging.dlq.DLQStatus;
import com.hsamid.bikerental.common.monitoring.DLQHealthProvider;
import com.hsamid.bikerental.user.query.dlq.UserFailedProjection;
import com.hsamid.bikerental.user.query.dlq.UserFailedProjectionRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * User context implementation of DLQHealthProvider.
 * Provides health metrics for user projection failures without coupling common module to user context.
 */
@Component
public class UserDLQHealthProvider implements DLQHealthProvider {

    private final UserFailedProjectionRepository repository;
    private final MongoTemplate mongoTemplate;

    public UserDLQHealthProvider(UserFailedProjectionRepository repository,
                                MongoTemplate mongoTemplate) {
        this.repository = repository;
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public String getContextName() {
        return "user";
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

        UserFailedProjection oldest = mongoTemplate.findOne(query, UserFailedProjection.class);
        return Optional.ofNullable(oldest).map(UserFailedProjection::getFailedAt);
    }

    @Override
    public Optional<Long> getOldestPendingSequence() {
        Query query = new Query(Criteria.where("status").is(DLQStatus.PENDING)
                        .and("globalSequence").ne(null))
                .with(Sort.by(Sort.Direction.ASC, "globalSequence"))
                .limit(1);

        UserFailedProjection oldest = mongoTemplate.findOne(query, UserFailedProjection.class);
        return Optional.ofNullable(oldest).map(UserFailedProjection::getGlobalSequence);
    }
}
