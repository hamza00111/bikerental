package com.hsamid.bikerental.user.command.domain;

import com.hsamid.bikerental.common.domain.AggregateRoot;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.valueobjects.user.UserStatus;
import com.hsamid.bikerental.common.valueobjects.user.VerificationToken;
import com.hsamid.bikerental.user.command.domain.events.*;
import com.hsamid.bikerental.user.command.domain.exception.*;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
public class User extends AggregateRoot {

    private final String userId;
    private String firstName;
    private String lastName;
    private String email;
    private UserStatus status;
    private VerificationToken verificationToken;

    /**
     * Protected constructor for subclasses.
     * Aggregates should use static factory methods, not public constructors.
     *
     * @param userId The unique identifier for the user aggregate
     */
    private User(String userId) {
        super(userId);
        this.userId = userId;
    }

    public static User register(String userId, String firstName, String lastName, String email) {
        if (userId == null || userId.isBlank()) {
            throw new InvalidUserStateException("User ID cannot be empty");
        }

        if (firstName == null || firstName.isBlank()) {
            throw new InvalidUserStateException("First name cannot be empty");
        }

        if (lastName == null || lastName.isBlank()) {
            throw new InvalidUserStateException("Last name cannot be empty");
        }

        if (email == null || email.isBlank()) {
            throw new InvalidUserStateException("Email cannot be empty");
        }

        User user = new User(userId);
        user.applyEvent(new UserRegisteredEvent(userId, firstName, lastName, email, UserStatus.NOT_VERIFIED));

        return user;
    }

    /**
     * Static factory method for rehydrating from event history.
     */
    public static User fromHistory(String userId, List<DomainEvent> history) {
        if (history.isEmpty()) {
            throw new IllegalArgumentException("Cannot rehydrate user with empty event history");
        }

        User user = new User(userId);
        user.loadFromHistory(history);
        return user;
    }

    /**
     * Generate a verification token for the user.
     * This is called as part of the registration saga after UserRegisteredEvent.
     * Business rules:
     * - User must not already be verified
     * - Token is generated with expiration
     */
    public void generateVerificationToken() {
        if (status == UserStatus.VERIFIED) {
            throw new InvalidUserStateException("User " + userId + " is already verified");
        }

        VerificationToken token = VerificationToken.generate();
        applyEvent(new VerificationTokenGeneratedEvent(userId, token.token(), token.expiresAt()));
    }

    /**
     * Verify email with token.
     * Business rules:
     * - User must not already be verified
     * - Token must be valid and not expired
     */
    public void verifyEmail(String tokenToValidate) {
        // Business rule: Cannot verify already verified user
        if (status == UserStatus.VERIFIED) {
            throw new EmailAlreadyVerifiedException(userId);
        }

        // Business rule: Must have a verification token
        if (verificationToken == null) {
            throw new InvalidUserStateException(
                "User " + userId + " has no verification token"
            );
        }

        // Business rule: Token must not be expired
        if (verificationToken.isExpired()) {
            throw new VerificationTokenExpiredException(
                userId, verificationToken.expiresAt()
            );
        }

        // Business rule: Token must match
        if (!verificationToken.token().equals(tokenToValidate)) {
            throw new InvalidVerificationTokenException(userId);
        }

        // Apply verification event
        applyEvent(new UserEmailVerifiedEvent(userId, LocalDateTime.now()));
    }

    /**
     * Generate new verification token (for resend).
     * Business rules:
     * - User must not already be verified
     */
    public void resendVerificationToken() {
        if (status == UserStatus.VERIFIED) {
            throw new EmailAlreadyVerifiedException(userId);
        }

        VerificationToken newToken = VerificationToken.generate();
        applyEvent(new VerificationTokenGeneratedEvent(
            userId, newToken.token(), newToken.expiresAt()
        ));
    }

    @Override
    protected void apply(DomainEvent event) {
        if (!(event instanceof UserEvent userEvent)) {
            throw new IllegalArgumentException(
                    "User aggregate can only apply UserEvent, received: " +
                            event.getClass().getName()
            );
        }

        switch (userEvent) {
            case UserRegisteredEvent e -> apply(e);
            case VerificationTokenGeneratedEvent e -> apply(e);
            case UserEmailVerifiedEvent e -> apply(e);
            case VerificationEmailSentEvent e -> apply(e);
        }
    }

    private void apply(UserRegisteredEvent event) {
        this.firstName = event.getFirstName();
        this.lastName = event.getLastName();
        this.email = event.getEmail();
        this.status = event.getStatus();
    }

    private void apply(VerificationTokenGeneratedEvent event) {
        this.verificationToken = new VerificationToken(
            event.getToken(),
            event.getExpiresAt()
        );
    }

    private void apply(UserEmailVerifiedEvent event) {
        this.status = UserStatus.VERIFIED;
        this.verificationToken = null;
    }

    private void apply(VerificationEmailSentEvent event) {
        // This is for audit trail only, no state change needed
        // Could track "lastEmailSentAt" if needed for rate limiting
    }
}
