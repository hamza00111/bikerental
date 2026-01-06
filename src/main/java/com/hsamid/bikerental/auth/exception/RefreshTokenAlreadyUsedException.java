package com.hsamid.bikerental.auth.exception;

public class RefreshTokenAlreadyUsedException extends RuntimeException {
    public RefreshTokenAlreadyUsedException() {
        super("Refresh token already used. Rotation attacked detected");
    }
}
