package com.hsamid.bikerental.user.command.application;

import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.domain.EventStore;
import com.hsamid.bikerental.common.messaging.EventHandler;
import com.hsamid.bikerental.user.command.domain.User;
import com.hsamid.bikerental.user.command.domain.events.UserEmailVerifiedEvent;
import com.hsamid.bikerental.user.command.domain.events.UserEvent;
import com.hsamid.bikerental.user.command.domain.events.VerificationTokenGeneratedEvent;
import com.hsamid.bikerental.user.command.domain.exception.UserNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Process manager that handles email sending when verification events occur.
 */
@Component
@Slf4j
public class VerificationEmailNotifier implements EventHandler<UserEvent> {

    private final EmailService emailService;
    private final EventStore<String> eventStore;

    public VerificationEmailNotifier(
            EmailService emailService, EventStore<String> eventStore) {
        this.emailService = emailService;
        this.eventStore = eventStore;
    }

    @Override
    public void handle(UserEvent event) {
        switch (event) {
            case VerificationTokenGeneratedEvent e -> onTokenGenerated(e);
            case UserEmailVerifiedEvent e -> onEmailVerified(e);
            default -> {
                // Ignore other events
            }
        }
    }

    /**
     * When verification token is generated, send verification email.
     * This happens during registration or when user requests resend.
     */
    private void onTokenGenerated(VerificationTokenGeneratedEvent event) {
        log.info("Sending verification email for user: {}", event.getUserId());

        List<DomainEvent> eventHistory = eventStore.getEventsForAggregate(event.getUserId());
        if (eventHistory.isEmpty()) {
            throw new UserNotFoundException(event.getUserId());
        }

        User user = User.fromHistory(event.getUserId(), eventHistory);

        emailService.sendVerificationEmail(
            user.getUserId(),
            user.getEmail(),
            user.getFirstName(),
            event.getToken()
        );

        log.info("Verification email sent to: {}", user.getEmail());
    }

    /**
     * When email is verified, send success notification.
     */
    private void onEmailVerified(UserEmailVerifiedEvent event) {
        log.info("Sending verification success email for user: {}", event.getUserId());

        List<DomainEvent> eventHistory = eventStore.getEventsForAggregate(event.getUserId());
        if (eventHistory.isEmpty()) {
            throw new UserNotFoundException(event.getUserId());
        }

        User user = User.fromHistory(event.getUserId(), eventHistory);

        emailService.sendVerificationSuccessEmail(
            user.getEmail(),
            user.getFirstName()
        );
    }
}
