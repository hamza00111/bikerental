package com.hsamid.bikerental.user.query.repository;

import com.hsamid.bikerental.user.query.readmodel.UserCredential;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository for accessing user credentials stored separately from events.
 * This allows secure storage and management of passwords without polluting
 * the event store with sensitive data.
 */
@Repository
public interface UserCredentialRepository extends MongoRepository<UserCredential, String> {

    /**
     * Find credential by user ID.
     *
     * @param userId the user ID
     * @return Optional containing the credential if found
     */
    Optional<UserCredential> findByUserId(String userId);
}
