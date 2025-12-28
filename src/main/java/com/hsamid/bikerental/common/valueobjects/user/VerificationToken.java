package com.hsamid.bikerental.common.valueobjects.user;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Value object representing email verification token.
 * Immutable and self-validating.
 */
public record VerificationToken(String token, LocalDateTime expiresAt) {

    private static final int EXPIRATION_HOURS = 24;

    public VerificationToken {
        Objects.requireNonNull(token, "Token cannot be null");
        Objects.requireNonNull(expiresAt, "Expiration date cannot be null");

        if (token.isBlank()) {
            throw new IllegalArgumentException("Token cannot be blank");
        }
    }

    /**
     * Generate a new verification token valid for 24 hours.
     */
    public static VerificationToken generate() {
        String token = UUID.randomUUID().toString();
        LocalDateTime expiresAt = LocalDateTime.now().plusHours(EXPIRATION_HOURS);
        return new VerificationToken(token, expiresAt);
    }

    /**
     * Check if token has expired.
     */
    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiresAt);
    }

    /**
     * Validate token matches and hasn't expired.
     */
    public boolean isValid(String tokenToValidate) {
        return token.equals(tokenToValidate) && !isExpired();
    }
}
