package com.hsamid.bikerental.auth.infrastructure.persistence;

import com.hsamid.bikerental.auth.domain.RefreshToken;
import com.hsamid.bikerental.auth.repository.RefreshTokenRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Adapter that wraps MongoDB repository for RefreshToken persistence.
 * Uses blocking MongoDB repository - operations are called from boundedElastic scheduler
 * in AuthController to avoid blocking reactive threads.
 */
@Repository
public class MongoRefreshTokenRepositoryAdapter implements RefreshTokenRepository {

    private final MongoRefreshTokenRepository mongoRefreshTokenRepository;

    public MongoRefreshTokenRepositoryAdapter(MongoRefreshTokenRepository mongoRefreshTokenRepository) {
        this.mongoRefreshTokenRepository = mongoRefreshTokenRepository;
    }

    @Override
    public Optional<RefreshToken> findByTokenId(String tokenId) {
        return mongoRefreshTokenRepository.findByTokenId(tokenId);
    }

    @Override
    public void deleteByUserId(String userId) {
        mongoRefreshTokenRepository.deleteByUserId(userId);
    }

    @Override
    public void save(RefreshToken refreshToken) {
        mongoRefreshTokenRepository.save(refreshToken);
    }

    @Override
    public void revokeAllByUserId(String userId) {
        mongoRefreshTokenRepository.deleteByUserId(userId);
    }
}
