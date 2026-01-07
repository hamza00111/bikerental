package com.hsamid.bikerental.user.command.application;

import com.hsamid.bikerental.common.application.CommandHandler;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.domain.EventStore;
import com.hsamid.bikerental.common.messaging.EventBus;
import com.hsamid.bikerental.common.valueobjects.user.UserRole;
import com.hsamid.bikerental.user.command.domain.User;
import com.hsamid.bikerental.user.command.domain.commands.*;
import com.hsamid.bikerental.user.command.domain.exception.*;
import com.hsamid.bikerental.user.command.domain.repository.UniqueEmailRepository;
import com.hsamid.bikerental.user.command.domain.repository.UserEmail;
import com.hsamid.bikerental.user.command.infrastructure.security.PasswordContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@Slf4j
public class UserCommandHandler extends CommandHandler<String> {

    private final UniqueEmailRepository uniqueEmailRepository;

    public UserCommandHandler(EventStore<String> eventStore,
                              @Qualifier("userEventBus") EventBus eventBus,
                              UniqueEmailRepository uniqueEmailRepository) {
        super(eventStore, eventBus);
        this.uniqueEmailRepository = uniqueEmailRepository;
    }

    public void handleRegisterUserCommand(RegisterUserCommand cmd) {
        log.info("Handling RegisterUserCommand for user: {}", cmd.userId());
        List<DomainEvent> existingEvents = eventStore.getEventsForAggregate(cmd.userId());
        if (!existingEvents.isEmpty()) {
            throw new UserAlreadyExistsException(cmd.userId());
        }

        if (uniqueEmailRepository.existsByEmail(cmd.email())) {
            throw new UserAlreadyExistsException(cmd.email());
        }
        List<UserRole> roles = cmd.roles();
        if (roles == null || roles.isEmpty()) {
            roles = List.of(UserRole.USER);
        }
        try {
            PasswordContext.setPlainPassword(cmd.password());
            User user = User.register(
                    cmd.userId(),
                    cmd.firstName(),
                    cmd.lastName(),
                    cmd.email(),
                    roles);
            persistAndPublishEvents(cmd.userId(), user, -1);
            uniqueEmailRepository.save(new UserEmail(cmd.email(), cmd.userId(), LocalDateTime.now()));
            log.info("Successfully registered user: {}", cmd.userId());
        } finally {
            PasswordContext.clear();
        }
    }

    /**
     * Handle email verification command.
     * EVENT SOURCING: Load aggregate from event history, verify email, persist events.
     */
    public void handleVerifyEmailCommand(VerifyEmailCommand cmd) {
        log.info("Handling VerifyEmailCommand for user: {}", cmd.userId());

        List<DomainEvent> history = eventStore.getEventsForAggregate(cmd.userId());

        if (history.isEmpty()) {
            throw new UserNotFoundException(cmd.userId());
        }

        User user = loadUserFromHistory(cmd.userId());

        user.verifyEmail(cmd.token());

        persistAndPublishEvents(cmd.userId(), user, user.getVersion());

        log.info("Successfully verified email for user: {}", cmd.userId());
    }

    /**
     * Handle resend verification email command.
     * Generates new token and triggers email send.
     */
    public void handleResendVerificationEmailCommand(ResendVerificationEmailCommand cmd) {
        log.info("Handling ResendVerificationEmailCommand for user: {}", cmd.userId());

        List<DomainEvent> history = eventStore.getEventsForAggregate(cmd.userId());

        if (history.isEmpty()) {
            throw new UserNotFoundException(cmd.userId());
        }

        User user = loadUserFromHistory(cmd.userId());

        user.resendVerificationToken();

        persistAndPublishEvents(cmd.userId(), user, user.getVersion());

        log.info("Successfully generated new verification token for user: {}", cmd.userId());
    }

    /**
     * Handle generate verification token command.
     * This is typically called by UserRegistrationSaga after UserRegisteredEvent.
     * Creates proper causation chain: UserRegisteredEvent → GenerateVerificationTokenCommand → VerificationTokenGeneratedEvent
     */
    public void handleGenerateVerificationTokenCommand(GenerateVerificationTokenCommand cmd) {
        log.info("Handling GenerateVerificationTokenCommand for user: {}", cmd.userId());

        User user = loadUserFromHistory(cmd.userId());

        user.generateVerificationToken();

        persistAndPublishEvents(cmd.userId(), user, user.getVersion());

        log.info("Successfully generated verification token for user: {}", cmd.userId());
    }

    private User loadUserFromHistory(String userId) {
        List<DomainEvent> history = eventStore.getEventsForAggregate(userId);

        if (history.isEmpty()) {
            throw new UserNotFoundException(userId);
        }

        return User.fromHistory(userId, history);
    }

}
