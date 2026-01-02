package com.hsamid.bikerental.user.command.application;

import com.hsamid.bikerental.common.application.CommandBus;
import com.hsamid.bikerental.common.messaging.EventHandler;
import com.hsamid.bikerental.user.command.domain.commands.GenerateVerificationTokenCommand;
import com.hsamid.bikerental.user.command.domain.events.UserEvent;
import com.hsamid.bikerental.user.command.domain.events.UserRegisteredEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/**
 * Saga (process manager) that orchestrates the user registration workflow.
 *
 * Responsibilities:
 * - When UserRegisteredEvent occurs, generate verification token
 *
 * This creates proper event causation chains:
 * RegisterUserCommand → UserRegisteredEvent → GenerateVerificationTokenCommand → VerificationTokenGeneratedEvent
 */
@Component
@Slf4j
public class UserRegistrationSaga implements EventHandler<UserEvent> {

    private final CommandBus commandBus;

    public UserRegistrationSaga(@Qualifier("simpleUserCommandBus") CommandBus commandBus) {
        this.commandBus = commandBus;
    }

    @Override
    public void handle(UserEvent event) {
        switch (event) {
            case UserRegisteredEvent e -> onUserRegistered(e);
            default -> {
            }
        }
    }

    /**
     * When a user is registered, automatically generate a verification token.
     * The verification token generation command will have causationId = UserRegisteredEvent.eventId
     * creating a proper causation chain.
     */
    private void onUserRegistered(UserRegisteredEvent event) {
        log.info("User registered, generating verification token for user: {}", event.getUserId());

        GenerateVerificationTokenCommand command = new GenerateVerificationTokenCommand(
            event.getUserId(),
            event.getCorrelationId(),  // Maintain correlation across the workflow
            event.getEventId()          // This event caused this command
        );

        commandBus.dispatch(command);

        log.info("Verification token generation command dispatched for user: {}", event.getUserId());
    }
}
