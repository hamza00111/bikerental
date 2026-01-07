package com.hsamid.bikerental.user.command.domain.commands;

import com.hsamid.bikerental.common.domain.exception.InvalidCommandException;
import com.hsamid.bikerental.common.valueobjects.user.UserRole;

import java.util.List;

public record RegisterUserCommand(
    String userId,
    String firstName,
    String lastName,
    String email,
    String password,
    String correlationId,
    List<UserRole> roles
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
        return null;
    }

    @Override
    public void validate() throws InvalidCommandException {
        if (userId == null || userId.isBlank()) {
            throw new InvalidCommandException("User ID cannot be empty");
        }
        if (firstName == null || firstName.isBlank()) {
            throw new InvalidCommandException("First name cannot be empty");
        }
        if (lastName == null || lastName.isBlank()) {
            throw new InvalidCommandException("Last name cannot be empty");
        }
        if (email == null || email.isBlank()) {
            throw new InvalidCommandException("Email cannot be empty");
        }
        if (password == null || password.isBlank()) {
            throw new InvalidCommandException("Password cannot be empty");
        }
        if (correlationId == null) {
            throw new InvalidCommandException("Correlation ID cannot be null");
        }
    }
}
