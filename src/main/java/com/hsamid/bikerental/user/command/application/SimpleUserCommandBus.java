package com.hsamid.bikerental.user.command.application;

import com.hsamid.bikerental.common.application.CommandBus;
import com.hsamid.bikerental.common.domain.Command;
import com.hsamid.bikerental.common.messaging.EventContext;
import com.hsamid.bikerental.user.command.domain.commands.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component("simpleUserCommandBus")
@Slf4j
public class SimpleUserCommandBus implements CommandBus {

    private final UserCommandHandler userCommandHandler;

    public SimpleUserCommandBus(UserCommandHandler userCommandHandler) {
        this.userCommandHandler = userCommandHandler;
    }

    @Override
    @Transactional
    public <T extends Command> void dispatch(T command) {
        try {
            validateAndEnrichEventContextWithTracingContext(command);

            if (command instanceof UserCommand userCommand) {
                dispatchUserCommand(userCommand);
            } else {
                throw new UnsupportedOperationException(
                        "No handler registered for command type: " + command.getClass().getName()
                );
            }

            log.info("Successfully handled command: {} [correlationId={}, causationId={}]",
                    command.getClass().getSimpleName(),
                    command.getCorrelationId(),
                    command.getCausationId() != null ? command.getCausationId() : "none");
        } finally {
            EventContext.clear();
        }
    }

    private void dispatchUserCommand(UserCommand command) {
        switch (command) {
            case RegisterUserCommand cmd -> userCommandHandler.handleRegisterUserCommand(cmd);
            case GenerateVerificationTokenCommand cmd -> userCommandHandler.handleGenerateVerificationTokenCommand(cmd);
            case VerifyEmailCommand cmd -> userCommandHandler.handleVerifyEmailCommand(cmd);
            case ResendVerificationEmailCommand cmd -> userCommandHandler.handleResendVerificationEmailCommand(cmd);
        }
    }
}
