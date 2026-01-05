package com.hsamid.bikerental.user.command.application;

import com.hsamid.bikerental.common.application.CommandBus;
import com.hsamid.bikerental.common.application.LoggingCommandInterceptor;
import com.hsamid.bikerental.common.domain.Command;
import com.hsamid.bikerental.common.messaging.EventContext;
import com.hsamid.bikerental.user.command.domain.commands.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * CommandBus implementation for User aggregate commands.
 * Includes Axon Framework-style interceptor for lifecycle logging and performance tracking.
 */
@Component("simpleUserCommandBus")
@Slf4j
public class SimpleUserCommandBus implements CommandBus {

    private final UserCommandHandler userCommandHandler;
    private final LoggingCommandInterceptor loggingInterceptor;

    public SimpleUserCommandBus(UserCommandHandler userCommandHandler,
                                LoggingCommandInterceptor loggingInterceptor) {
        this.userCommandHandler = userCommandHandler;
        this.loggingInterceptor = loggingInterceptor;
    }

    @Override
    @Transactional
    public <T extends Command> void dispatch(T command) {
        long startTime = System.currentTimeMillis();

        try {
            // Step 1: Validate and set context (correlationId, aggregateId, causationId)
            validateAndEnrichEventContextWithTracingContext(command);

            // Step 2: Log command reception (Axon-style interceptor)
            loggingInterceptor.onCommandReceived(command);

            // Step 3: Dispatch to handler
            if (command instanceof UserCommand userCommand) {
                dispatchUserCommand(userCommand);
            } else {
                throw new UnsupportedOperationException(
                        "No handler registered for command type: " + command.getClass().getName()
                );
            }

            // Step 4: Log successful handling with timing
            long executionTime = System.currentTimeMillis() - startTime;
            loggingInterceptor.onCommandHandled(command, executionTime);

        } catch (Exception e) {
            // Log failed handling with timing and error context
            long executionTime = System.currentTimeMillis() - startTime;
            loggingInterceptor.onCommandFailed(command, e, executionTime);
            throw e; // Re-throw to maintain transaction rollback behavior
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
