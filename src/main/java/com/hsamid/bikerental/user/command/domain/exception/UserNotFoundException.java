package com.hsamid.bikerental.user.command.domain.exception;

public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(String userId) {
        super(String.format("User not found: %s", userId));
    }
}
