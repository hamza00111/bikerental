package com.hsamid.bikerental.user.command.domain.commands;

import com.hsamid.bikerental.common.domain.exception.InvalidCommandException;

import java.util.UUID;

public record GenerateVerificationTokenCommand(
    String userId,
    String correlationId,
    String causationId,
    String commandId
) implements UserCommand {

    public GenerateVerificationTokenCommand {
        if (commandId == null) {
            commandId = UUID.randomUUID().toString();
        }
    }

    @Override
    public String userId() {
        return userId;
    }

    @Override
    public String getCommandId() {
        return commandId;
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
        if (correlationId == null) {
            throw new InvalidCommandException("Correlation ID cannot be null");
        }
    }
}
