package com.hsamid.bikerental.auth.domain;

import java.time.Instant;

public record RefreshTokenData(
        String tokenId,
        String token,
        String tokenHash,
        Instant expiresAt
) {
}
