package com.hsamid.bikerental.user.command.domain.exception;

public class EmailAlreadyVerifiedException extends RuntimeException {

    public EmailAlreadyVerifiedException(String userId) {
        super(String.format(
            "Email for user %s is already verified",
            userId
        ));
    }
}
