package com.hsamid.bikerental.user.command.domain.commands;

import com.hsamid.bikerental.common.domain.exception.InvalidCommandException;

public record VerifyEmailCommand(
    String userId,
    String token,
    String correlationId,
    String causationId
) implements UserCommand {

    @Override
    public String userId() {
        return userId;
    }

    @Override
    public String getCorrelationId() {
        return correlationId;
    }

    @Override
    public String getCausationId() {
        return causationId;
    }

    @Override
    public void validate() throws InvalidCommandException {
        if (userId == null || userId.isBlank()) {
            throw new InvalidCommandException("User ID cannot be empty");
        }
        if (token == null || token.isBlank()) {
            throw new InvalidCommandException("Verification token cannot be empty");
        }
        if (correlationId == null) {
            throw new InvalidCommandException("Correlation ID cannot be null");
        }
    }
}
