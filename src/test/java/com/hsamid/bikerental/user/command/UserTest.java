package com.hsamid.bikerental.user.command;

import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.valueobjects.user.UserStatus;
import com.hsamid.bikerental.user.command.domain.User;
import com.hsamid.bikerental.user.command.domain.events.UserEmailVerifiedEvent;
import com.hsamid.bikerental.user.command.domain.events.UserRegisteredEvent;
import com.hsamid.bikerental.user.command.domain.events.VerificationTokenGeneratedEvent;
import com.hsamid.bikerental.user.command.domain.exception.EmailAlreadyVerifiedException;
import com.hsamid.bikerental.user.command.domain.exception.InvalidUserStateException;
import com.hsamid.bikerental.user.command.domain.exception.InvalidVerificationTokenException;
import com.hsamid.bikerental.user.command.domain.exception.VerificationTokenExpiredException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("User Aggregate Tests")
class UserTest {

    private static final String USER_ID = "user-123";
    private static final String FIRST_NAME = "John";
    private static final String LAST_NAME = "Doe";
    private static final String EMAIL = "john.doe@example.com";
    private static final String PASSWORD_HASH = "$2a$12$hashedPassword";

    @Nested
    @DisplayName("User Registration")
    class UserRegistration {

        @Test
        @DisplayName("Given valid inputs, when registering user, then verification token is generated")
        void register_shouldGenerateVerificationToken() {
            // When
            User user = User.register(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, PASSWORD_HASH);

            // Then
            List<DomainEvent> uncommittedEvents = user.getUncommittedEvents();

            assertEquals(2, uncommittedEvents.size(),
                "Should emit UserRegisteredEvent and VerificationTokenGeneratedEvent");

            assertInstanceOf(UserRegisteredEvent.class,
                    uncommittedEvents.get(0),
                    "First event should be UserRegisteredEvent");

            assertInstanceOf(VerificationTokenGeneratedEvent.class,
                    uncommittedEvents.get(1),
                    "Second event should be VerificationTokenGeneratedEvent");

            UserRegisteredEvent registeredEvent = (UserRegisteredEvent) uncommittedEvents.get(0);
            assertEquals(USER_ID, registeredEvent.getUserId());
            assertEquals(FIRST_NAME, registeredEvent.getFirstName());
            assertEquals(LAST_NAME, registeredEvent.getLastName());
            assertEquals(EMAIL, registeredEvent.getEmail());
            assertEquals(PASSWORD_HASH, registeredEvent.getPassword());
            assertEquals(UserStatus.NOT_VERIFIED, registeredEvent.getStatus());

            VerificationTokenGeneratedEvent tokenEvent = (VerificationTokenGeneratedEvent) uncommittedEvents.get(1);
            assertEquals(USER_ID, tokenEvent.getUserId());
            assertNotNull(tokenEvent.getToken(), "Token should be generated");
            assertNotNull(tokenEvent.getExpiresAt(), "Token expiry should be set");
            assertTrue(tokenEvent.getExpiresAt().isAfter(LocalDateTime.now()),
                "Token should expire in the future");
        }

        @Test
        @DisplayName("Given null userId, when registering, then InvalidUserStateException")
        void register_withNullUserId_shouldThrowException() {
            assertThrows(InvalidUserStateException.class, () ->
                User.register(null, FIRST_NAME, LAST_NAME, EMAIL, PASSWORD_HASH)
            );
        }

        @Test
        @DisplayName("Given blank userId, when registering, then InvalidUserStateException")
        void register_withBlankUserId_shouldThrowException() {
            assertThrows(InvalidUserStateException.class, () ->
                User.register("", FIRST_NAME, LAST_NAME, EMAIL, PASSWORD_HASH)
            );
        }

        @Test
        @DisplayName("Given null firstName, when registering, then InvalidUserStateException")
        void register_withNullFirstName_shouldThrowException() {
            assertThrows(InvalidUserStateException.class, () ->
                User.register(USER_ID, null, LAST_NAME, EMAIL, PASSWORD_HASH)
            );
        }

        @Test
        @DisplayName("Given null lastName, when registering, then InvalidUserStateException")
        void register_withNullLastName_shouldThrowException() {
            assertThrows(InvalidUserStateException.class, () ->
                User.register(USER_ID, FIRST_NAME, null, EMAIL, PASSWORD_HASH)
            );
        }

        @Test
        @DisplayName("Given null email, when registering, then InvalidUserStateException")
        void register_withNullEmail_shouldThrowException() {
            assertThrows(InvalidUserStateException.class, () ->
                User.register(USER_ID, FIRST_NAME, LAST_NAME, null, PASSWORD_HASH)
            );
        }

        @Test
        @DisplayName("Given null password, when registering, then InvalidUserStateException")
        void register_withNullPassword_shouldThrowException() {
            assertThrows(InvalidUserStateException.class, () ->
                User.register(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, null)
            );
        }
    }

    @Nested
    @DisplayName("Email Verification")
    class EmailVerification {

        @Test
        @DisplayName("Given valid token, when verifying email, then user is verified")
        void verifyEmail_withValidToken_shouldVerifyUser() {
            // Given: User registered with verification token
            User user = User.register(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, PASSWORD_HASH);
            String token = extractTokenFromEvents(user.getUncommittedEvents());
            user.markEventsAsCommitted();

            // When: Verify with correct token
            user.verifyEmail(token);

            // Then: UserEmailVerifiedEvent is emitted
            List<DomainEvent> uncommittedEvents = user.getUncommittedEvents();
            assertEquals(1, uncommittedEvents.size());

            assertInstanceOf(UserEmailVerifiedEvent.class,
                    uncommittedEvents.getFirst(),
                    "Should emit UserEmailVerifiedEvent");

            UserEmailVerifiedEvent verifiedEvent = (UserEmailVerifiedEvent) uncommittedEvents.getFirst();
            assertEquals(USER_ID, verifiedEvent.getUserId());
            assertNotNull(verifiedEvent.getVerifiedAt());
        }

        @Test
        @DisplayName("Given invalid token, when verifying email, then InvalidVerificationTokenException")
        void verifyEmail_withInvalidToken_shouldThrowException() {
            // Given: User registered with verification token
            User user = User.register(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, PASSWORD_HASH);
            user.markEventsAsCommitted();

            // When/Then: Verify with wrong token
            assertThrows(InvalidVerificationTokenException.class, () ->
                user.verifyEmail("wrong-token-123")
            );
        }

        @Test
        @DisplayName("Given already verified user, when verifying email, then EmailAlreadyVerifiedException")
        void verifyEmail_whenAlreadyVerified_shouldThrowException() {
            // Given: User registered and already verified
            User user = User.register(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, PASSWORD_HASH);
            String token = extractTokenFromEvents(user.getUncommittedEvents());
            user.markEventsAsCommitted();

            user.verifyEmail(token);
            user.markEventsAsCommitted();

            // When/Then: Try to verify again
            assertThrows(EmailAlreadyVerifiedException.class, () ->
                user.verifyEmail(token)
            );
        }

        @Test
        @DisplayName("Given expired token, when verifying email, then VerificationTokenExpiredException")
        void verifyEmail_withExpiredToken_shouldThrowException() {
            // Given: User registered with expired token (simulated via event history)
            LocalDateTime pastExpiry = LocalDateTime.now().minusHours(25);
            String expiredToken = "expired-token";

            List<DomainEvent> history = List.of(
                new UserRegisteredEvent(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, PASSWORD_HASH, UserStatus.NOT_VERIFIED),
                new VerificationTokenGeneratedEvent(USER_ID, expiredToken, pastExpiry)
            );

            User user = User.fromHistory(USER_ID, history);

            // When/Then: Verify with expired token
            assertThrows(VerificationTokenExpiredException.class, () ->
                user.verifyEmail(expiredToken)
            );
        }

        @Test
        @DisplayName("Given user with no token, when verifying email, then InvalidUserStateException")
        void verifyEmail_withNoToken_shouldThrowException() {
            // Given: User rehydrated from only UserRegisteredEvent (no token event)
            List<DomainEvent> history = List.of(
                new UserRegisteredEvent(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, PASSWORD_HASH, UserStatus.NOT_VERIFIED)
            );

            User user = User.fromHistory(USER_ID, history);

            // When/Then: Try to verify without having a token
            assertThrows(InvalidUserStateException.class, () ->
                user.verifyEmail("any-token")
            );
        }
    }

    @Nested
    @DisplayName("Resend Verification Token")
    class ResendVerificationToken {

        @Test
        @DisplayName("Given not verified user, when generating new token, then new token is created")
        void generateNewVerificationToken_shouldGenerateNewToken() {
            // Given: User registered with initial token
            User user = User.register(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, PASSWORD_HASH);
            String initialToken = extractTokenFromEvents(user.getUncommittedEvents());
            user.markEventsAsCommitted();

            // When: Generate new verification token
            user.resendVerificationToken();

            // Then: New VerificationTokenGeneratedEvent is emitted
            List<DomainEvent> uncommittedEvents = user.getUncommittedEvents();
            assertEquals(1, uncommittedEvents.size());

            assertInstanceOf(VerificationTokenGeneratedEvent.class,
                    uncommittedEvents.getFirst(),
                    "Should emit VerificationTokenGeneratedEvent");

            VerificationTokenGeneratedEvent tokenEvent = (VerificationTokenGeneratedEvent) uncommittedEvents.getFirst();
            assertEquals(USER_ID, tokenEvent.getUserId());
            assertNotNull(tokenEvent.getToken());
            assertNotEquals(initialToken, tokenEvent.getToken(),
                "New token should be different from initial token");
        }

        @Test
        @DisplayName("Given already verified user, when generating new token, then EmailAlreadyVerifiedException")
        void generateNewVerificationToken_whenAlreadyVerified_shouldThrowException() {
            // Given: User registered and verified
            User user = User.register(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, PASSWORD_HASH);
            String token = extractTokenFromEvents(user.getUncommittedEvents());
            user.markEventsAsCommitted();

            user.verifyEmail(token);
            user.markEventsAsCommitted();

            // When/Then: Try to generate new token for verified user
            assertThrows(EmailAlreadyVerifiedException.class, user::resendVerificationToken
            );
        }
    }

    @Nested
    @DisplayName("Event Sourcing")
    class EventSourcing {

        @Test
        @DisplayName("Given event history, when rehydrating user, then state is reconstructed")
        void fromHistory_shouldReconstructState() {
            // Given: Event history for a registered user
            String token = "test-token-123";
            LocalDateTime expiresAt = LocalDateTime.now().plusHours(24);

            List<DomainEvent> history = List.of(
                new UserRegisteredEvent(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, PASSWORD_HASH, UserStatus.NOT_VERIFIED),
                new VerificationTokenGeneratedEvent(USER_ID, token, expiresAt)
            );

            // When: Rehydrate user from history
            User user = User.fromHistory(USER_ID, history);

            // Then: State is correctly reconstructed
            assertEquals(USER_ID, user.getUserId());
            assertEquals(FIRST_NAME, user.getFirstName());
            assertEquals(LAST_NAME, user.getLastName());
            assertEquals(EMAIL, user.getEmail());
            assertEquals(UserStatus.NOT_VERIFIED, user.getStatus());
            assertNotNull(user.getVerificationToken());
            assertEquals(token, user.getVerificationToken().token());
        }

        @Test
        @DisplayName("Given verified user history, when rehydrating, then token is cleared")
        void fromHistory_withVerifiedUser_shouldClearToken() {
            // Given: Event history for a verified user
            String token = "test-token-123";
            LocalDateTime expiresAt = LocalDateTime.now().plusHours(24);

            List<DomainEvent> history = List.of(
                new UserRegisteredEvent(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, PASSWORD_HASH, UserStatus.NOT_VERIFIED),
                new VerificationTokenGeneratedEvent(USER_ID, token, expiresAt),
                new UserEmailVerifiedEvent(USER_ID, LocalDateTime.now())
            );

            // When: Rehydrate user from history
            User user = User.fromHistory(USER_ID, history);

            // Then: User is verified and token is cleared
            assertEquals(UserStatus.VERIFIED, user.getStatus());
            assertNull(user.getVerificationToken(), "Verification token should be cleared after verification");
        }

        @Test
        @DisplayName("Given empty history, when rehydrating, then IllegalArgumentException")
        void fromHistory_withEmptyHistory_shouldThrowException() {
            assertThrows(IllegalArgumentException.class, () ->
                User.fromHistory(USER_ID, List.of())
            );
        }
    }

    /**
     * Helper method to extract verification token from uncommitted events
     */
    private String extractTokenFromEvents(List<DomainEvent> events) {
        return events.stream()
            .filter(e -> e instanceof VerificationTokenGeneratedEvent)
            .map(e -> ((VerificationTokenGeneratedEvent) e).getToken())
            .findFirst()
            .orElseThrow(() -> new AssertionError("No VerificationTokenGeneratedEvent found"));
    }
}
