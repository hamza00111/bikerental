package com.hsamid.bikerental.auth.repository;

import com.hsamid.bikerental.auth.domain.RefreshToken;

import java.util.Optional;

public interface RefreshTokenRepository {

    Optional<RefreshToken> findByTokenId(String tokenId);

    void deleteByUserId(String userId);

    void save(RefreshToken refreshToken);

    void revokeAllByUserId(String userId);
}
