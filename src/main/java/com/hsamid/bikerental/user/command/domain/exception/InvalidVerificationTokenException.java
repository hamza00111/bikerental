package com.hsamid.bikerental.user.command.domain.exception;

public class InvalidVerificationTokenException extends RuntimeException {

    public InvalidVerificationTokenException(String userId) {
        super(String.format(
            "Invalid verification token for user %s",
            userId
        ));
    }
}
