package com.hsamid.bikerental.auth.domain;

public record RefreshTokenClaims(
        String tokenId,
        String userId
) {
}
