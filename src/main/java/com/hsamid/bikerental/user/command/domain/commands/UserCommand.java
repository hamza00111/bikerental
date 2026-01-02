package com.hsamid.bikerental.user.command.domain.commands;

import com.hsamid.bikerental.common.domain.Command;

public sealed interface UserCommand extends Command
    permits
        RegisterUserCommand,
        GenerateVerificationTokenCommand,
        VerifyEmailCommand,
        ResendVerificationEmailCommand {

    String userId();

    default String getAggregateId() {
        return userId();
    }
}
