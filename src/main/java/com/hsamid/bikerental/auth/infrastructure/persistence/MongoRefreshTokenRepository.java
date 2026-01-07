package com.hsamid.bikerental.auth.infrastructure.persistence;

import com.hsamid.bikerental.auth.domain.RefreshToken;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MongoRefreshTokenRepository extends MongoRepository<RefreshToken, String> {

    Optional<RefreshToken> findByTokenId(String tokenId);

    void deleteByUserId(String userId);
}
