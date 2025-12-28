package com.hsamid.bikerental.user.query.repository;

import com.hsamid.bikerental.user.query.readmodel.UserReadModel;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserReadRepository extends MongoRepository<UserReadModel, String> {

    Optional<UserReadModel> findByUserId(String userId);

    Optional<UserReadModel> findByEmail(String email);

    Optional<UserReadModel> findByVerificationToken(String token);
}
