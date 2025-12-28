package com.hsamid.bikerental.user.command.domain.exception;

import java.time.LocalDateTime;

public class VerificationTokenExpiredException extends RuntimeException {

    public VerificationTokenExpiredException(String userId, LocalDateTime expiredAt) {
        super(String.format(
            "Verification token for user %s expired at %s. Please request a new verification email.",
            userId, expiredAt
        ));
    }
}
