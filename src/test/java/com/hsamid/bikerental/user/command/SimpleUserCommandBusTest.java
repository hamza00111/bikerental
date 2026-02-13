package com.hsamid.bikerental.user.command;

import com.hsamid.bikerental.common.application.LoggingCommandInterceptor;
import com.hsamid.bikerental.common.domain.Command;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.domain.EventStore;
import com.hsamid.bikerental.common.domain.EventTypeRegistry;
import com.hsamid.bikerental.common.domain.exception.InvalidCommandException;
import com.hsamid.bikerental.common.messaging.EventBus;
import com.hsamid.bikerental.common.messaging.EventHandler;
import com.hsamid.bikerental.common.valueobjects.user.UserRole;
import com.hsamid.bikerental.common.valueobjects.user.UserStatus;
import com.hsamid.bikerental.user.command.application.SimpleUserCommandBus;
import com.hsamid.bikerental.user.command.application.UserCommandHandler;
import com.hsamid.bikerental.user.command.domain.commands.*;
import com.hsamid.bikerental.user.command.domain.events.UserEmailVerifiedEvent;
import com.hsamid.bikerental.user.command.domain.events.UserRegisteredEvent;
import com.hsamid.bikerental.user.command.domain.events.VerificationEmailSentEvent;
import com.hsamid.bikerental.user.command.domain.events.VerificationTokenGeneratedEvent;
import com.hsamid.bikerental.user.command.domain.exception.*;

import com.hsamid.bikerental.common.messaging.EventContext;

import java.time.LocalDateTime;

import com.hsamid.bikerental.user.command.domain.repository.UniqueEmailRepository;
import com.hsamid.bikerental.user.command.domain.repository.UserEmail;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@DisplayName("SimpleUserCommandBus Fixture Tests")
class SimpleUserCommandBusTest {

    private static final String USER_ID = "userId-1234";
    private static final String FIRST_NAME = "John";
    private static final String LAST_NAME = "Doe";
    private static final String EMAIL = "john.doe@example.com";
    private static final String PASSWORD = "SecurePassword123";
    private static final UUID CORRELATION_ID = UUID.randomUUID();
    private static final List<UserRole> ROLES = List.of(UserRole.USER);

    @Nested
    @DisplayName("Register User")
    class RegisterUser {

        @Test
        @DisplayName("Given no prior activity, when RegisterUserCommand, then UserRegisteredEvent")
        void canRegisterUser() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterUserCommand(USER_ID,
                            FIRST_NAME,
                            LAST_NAME,
                            EMAIL,
                            PASSWORD,
                            CORRELATION_ID.toString(),
                            null,
                            null))
                    .expectEvents(
                            new UserRegisteredEvent(
                                    USER_ID,
                                    FIRST_NAME,
                                    LAST_NAME,
                                    EMAIL,
                                    UserStatus.NOT_VERIFIED,
                                    LocalDateTime.now(), ROLES)
                    );
        }

        @Test
        @DisplayName("Given user already registered, when RegisterUserCommand, then UserAlreadyExistsException")
        void cannotRegisterUserTwice() {
            fixture()
                    .given(new UserRegisteredEvent(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, UserStatus.NOT_VERIFIED, LocalDateTime.now(), ROLES))
                    .when(new RegisterUserCommand(USER_ID,
                            FIRST_NAME,
                            LAST_NAME,
                            EMAIL,
                            PASSWORD,
                            CORRELATION_ID.toString(),
                            null,
                            null))
                    .expectException(UserAlreadyExistsException.class);
        }

        @Test
        @DisplayName("Given null userId, when RegisterUserCommand, then IllegalArgumentException")
        void cannotRegisterUserWithNullId() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterUserCommand(null,
                            FIRST_NAME,
                            LAST_NAME,
                            EMAIL,
                            PASSWORD,
                            CORRELATION_ID.toString(),
                            null,
                            null))
                    .expectException(InvalidCommandException.class);
        }

        @Test
        @DisplayName("Given blank userId, when RegisterUserCommand, then IllegalArgumentException")
        void cannotRegisterUserWithBlankId() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterUserCommand("",
                            FIRST_NAME,
                            LAST_NAME,
                            EMAIL,
                            PASSWORD,
                            CORRELATION_ID.toString(),
                            null,
                            null))
                    .expectException(InvalidCommandException.class);
        }

        @Test
        @DisplayName("Given null firstName, when RegisterUserCommand, then IllegalArgumentException")
        void cannotRegisterUserWithNullFirstName() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterUserCommand(USER_ID,
                            null,
                            LAST_NAME,
                            EMAIL,
                            PASSWORD,
                            CORRELATION_ID.toString(),
                            null,
                            null))
                    .expectException(InvalidCommandException.class);
        }

        @Test
        @DisplayName("Given blank firstName, when RegisterUserCommand, then IllegalArgumentException")
        void cannotRegisterUserWithBlankFirstName() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterUserCommand(USER_ID,
                            "",
                            LAST_NAME,
                            EMAIL,
                            PASSWORD,
                            CORRELATION_ID.toString(),
                            null,
                            null))
                    .expectException(InvalidCommandException.class);
        }

        @Test
        @DisplayName("Given null lastName, when RegisterUserCommand, then IllegalArgumentException")
        void cannotRegisterUserWithNullLastName() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterUserCommand(USER_ID,
                            FIRST_NAME,
                            null,
                            EMAIL,
                            PASSWORD,
                            CORRELATION_ID.toString(),
                            null,
                            null))
                    .expectException(InvalidCommandException.class);
        }

        @Test
        @DisplayName("Given blank lastName, when RegisterUserCommand, then IllegalArgumentException")
        void cannotRegisterUserWithBlankLastName() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterUserCommand(USER_ID,
                            FIRST_NAME,
                            "",
                            EMAIL,
                            PASSWORD,
                            CORRELATION_ID.toString(),
                            null,
                            null))
                    .expectException(InvalidCommandException.class);
        }

        @Test
        @DisplayName("Given null email, when RegisterUserCommand, then IllegalArgumentException")
        void cannotRegisterUserWithNullEmail() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterUserCommand(USER_ID,
                            FIRST_NAME,
                            LAST_NAME,
                            null,
                            PASSWORD,
                            CORRELATION_ID.toString(),
                            null,
                            null))
                    .expectException(InvalidCommandException.class);
        }

        @Test
        @DisplayName("Given blank email, when RegisterUserCommand, then IllegalArgumentException")
        void cannotRegisterUserWithBlankEmail() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterUserCommand(USER_ID,
                            FIRST_NAME,
                            LAST_NAME,
                            "",
                            PASSWORD,
                            CORRELATION_ID.toString(),
                            null,
                            null))
                    .expectException(InvalidCommandException.class);
        }

        @Test
        @DisplayName("Given null password, when RegisterUserCommand, then IllegalArgumentException")
        void cannotRegisterUserWithNullPassword() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterUserCommand(USER_ID,
                            FIRST_NAME,
                            LAST_NAME,
                            EMAIL,
                            null,
                            CORRELATION_ID.toString(),
                            null,
                            null))
                    .expectException(InvalidCommandException.class);
        }

        @Test
        @DisplayName("Given blank password, when RegisterUserCommand, then IllegalArgumentException")
        void cannotRegisterUserWithBlankPassword() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterUserCommand(USER_ID,
                            FIRST_NAME,
                            LAST_NAME,
                            EMAIL,
                            "",
                            CORRELATION_ID.toString(),
                            null,
                            null))
                    .expectException(InvalidCommandException.class);
        }

        @Test
        @DisplayName("Given different users, when RegisterUserCommand, then both users registered")
        void canRegisterMultipleUsers() {
            String userId2 = "userId-5678";
            String email2 = "jane.smith@example.com";

            fixture()
                    .given(new UserRegisteredEvent(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, UserStatus.NOT_VERIFIED, LocalDateTime.now(), ROLES))
                    .when(new RegisterUserCommand(userId2,
                            "Jane",
                            "Smith",
                            email2,
                            PASSWORD,
                            CORRELATION_ID.toString(),
                            null,
                            null))
                    .expectEvents(
                            new UserRegisteredEvent(userId2, "Jane", "Smith", email2, UserStatus.NOT_VERIFIED, LocalDateTime.now(), ROLES)
                    );
        }

        @Test
        @DisplayName("Given user with same email, when RegisterUserCommand, then UserAlreadyExistsException")
        void cannotRegisterUserWithExistingEmail() {
            fixture()
                    .given(new UserRegisteredEvent(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, UserStatus.NOT_VERIFIED, LocalDateTime.now(), ROLES))
                    .when(new RegisterUserCommand(USER_ID,
                            FIRST_NAME,
                            LAST_NAME,
                            EMAIL,
                            PASSWORD,
                            CORRELATION_ID.toString(),
                            null,
                            null))
                    .expectException(UserAlreadyExistsException.class);
        }
    }

    @Nested
    @DisplayName("Event Sourcing and Versioning")
    class EventSourcingAndVersioning {

        @Test
        @DisplayName("Given new user, when registering, then version is -1")
        void usesMinusOneVersionForNewAggregate() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterUserCommand(USER_ID,
                            FIRST_NAME,
                            LAST_NAME,
                            EMAIL,
                            PASSWORD,
                            CORRELATION_ID.toString(),
                            null,
                            null))
                    .expectEvents(
                            new UserRegisteredEvent(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, UserStatus.NOT_VERIFIED, LocalDateTime.now(), ROLES)
                    )
                    .expectVersion(-1);
        }

        @Test
        @DisplayName("Given user registered, when querying event store, then UserRegisteredEvent is present")
        void eventStorePersistsUserRegisteredEvent() {
            UserCommandBusFixture testFixture = fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterUserCommand(USER_ID,
                            FIRST_NAME,
                            LAST_NAME,
                            EMAIL,
                            PASSWORD,
                            CORRELATION_ID.toString(),
                            null,
                            null));

            List<DomainEvent> events = testFixture.eventStore.getEventsForAggregate(USER_ID);

            if (events.isEmpty()) {
                throw new AssertionError("Expected events in event store but found none");
            }

            if (!(events.getFirst() instanceof UserRegisteredEvent)) {
                throw new AssertionError("Expected UserRegisteredEvent but got " + events.getFirst().getClass()
                        .getSimpleName());
            }
        }
    }

    @Nested
    @DisplayName("Verify Email")
    class VerifyEmail {

        @Test
        @DisplayName("Given registered user with valid token, when VerifyEmailCommand, then UserEmailVerifiedEvent")
        void canVerifyEmailWithValidToken() {
            String token = "valid-token-123";
            LocalDateTime expiresAt = LocalDateTime.now().plusHours(24);

            fixture()
                    .given(
                            new UserRegisteredEvent(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, UserStatus.NOT_VERIFIED, LocalDateTime.now(), ROLES),
                            new VerificationTokenGeneratedEvent(USER_ID, token, expiresAt)
                    )
                    .when(new VerifyEmailCommand(USER_ID, token, CORRELATION_ID.toString(), null, null))
                    .expectEvents(new UserEmailVerifiedEvent(USER_ID, null));
        }

        @Test
        @DisplayName("Given registered user with invalid token, when VerifyEmailCommand, then InvalidVerificationTokenException")
        void cannotVerifyEmailWithInvalidToken() {
            String correctToken = "valid-token-123";
            String wrongToken = "wrong-token-456";
            LocalDateTime expiresAt = LocalDateTime.now().plusHours(24);

            fixture()
                    .given(
                            new UserRegisteredEvent(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, UserStatus.NOT_VERIFIED, LocalDateTime.now(), ROLES),
                            new VerificationTokenGeneratedEvent(USER_ID, correctToken, expiresAt)
                    )
                    .when(new VerifyEmailCommand(USER_ID, wrongToken, CORRELATION_ID.toString(), null, null))
                    .expectException(InvalidVerificationTokenException.class);
        }

        @Test
        @DisplayName("Given registered user with expired token, when VerifyEmailCommand, then VerificationTokenExpiredException")
        void cannotVerifyEmailWithExpiredToken() {
            String token = "expired-token-123";
            LocalDateTime expiresAt = LocalDateTime.now().minusHours(1); // Expired 1 hour ago

            fixture()
                    .given(
                            new UserRegisteredEvent(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, UserStatus.NOT_VERIFIED, LocalDateTime.now(), ROLES),
                            new VerificationTokenGeneratedEvent(USER_ID, token, expiresAt)
                    )
                    .when(new VerifyEmailCommand(USER_ID, token, CORRELATION_ID.toString(), null, null))
                    .expectException(VerificationTokenExpiredException.class);
        }

        @Test
        @DisplayName("Given already verified user, when VerifyEmailCommand, then EmailAlreadyVerifiedException")
        void cannotVerifyEmailWhenAlreadyVerified() {
            String token = "token-123";
            LocalDateTime expiresAt = LocalDateTime.now().plusHours(24);

            fixture()
                    .given(
                            new UserRegisteredEvent(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, UserStatus.NOT_VERIFIED, LocalDateTime.now(), ROLES),
                            new VerificationTokenGeneratedEvent(USER_ID, token, expiresAt),
                            new UserEmailVerifiedEvent(USER_ID, LocalDateTime.now())
                    )
                    .when(new VerifyEmailCommand(USER_ID, token, CORRELATION_ID.toString(), null, null))
                    .expectException(EmailAlreadyVerifiedException.class);
        }

        @Test
        @DisplayName("Given user not found, when VerifyEmailCommand, then UserNotFoundException")
        void cannotVerifyEmailForNonExistentUser() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new VerifyEmailCommand(USER_ID, "any-token", CORRELATION_ID.toString(), null, null))
                    .expectException(UserNotFoundException.class);
        }

        @Test
        @DisplayName("Given user without token, when VerifyEmailCommand, then InvalidUserStateException")
        void cannotVerifyEmailWithoutToken() {
            fixture()
                    .given(new UserRegisteredEvent(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, UserStatus.NOT_VERIFIED, LocalDateTime.now(), ROLES))
                    .when(new VerifyEmailCommand(USER_ID, "any-token", CORRELATION_ID.toString(), null, null))
                    .expectException(InvalidUserStateException.class);
        }

        @Test
        @DisplayName("Given user registered, when verifying email, then version is 1")
        void usesCorrectVersionWhenVerifying() {
            String token = "valid-token-123";
            LocalDateTime expiresAt = LocalDateTime.now().plusHours(24);

            fixture()
                    .given(
                            new UserRegisteredEvent(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, UserStatus.NOT_VERIFIED, LocalDateTime.now(), ROLES),
                            new VerificationTokenGeneratedEvent(USER_ID, token, expiresAt)
                    )
                    .when(new VerifyEmailCommand(USER_ID, token, CORRELATION_ID.toString(), null, null))
                    .expectEvents(new UserEmailVerifiedEvent(USER_ID, null))
                    .expectVersion(1); // Version 1 because we loaded from 2 events (version 0 and 1)
        }
    }

    @Nested
    @DisplayName("Resend Verification Email")
    class ResendVerificationEmail {

        @Test
        @DisplayName("Given not verified user, when ResendVerificationEmailCommand, then VerificationTokenGeneratedEvent")
        void canResendVerificationEmail() {
            String oldToken = "old-token-123";
            LocalDateTime oldExpiresAt = LocalDateTime.now().plusHours(24);

            fixture()
                    .given(
                            new UserRegisteredEvent(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, UserStatus.NOT_VERIFIED, LocalDateTime.now(), ROLES),
                            new VerificationTokenGeneratedEvent(USER_ID, oldToken, oldExpiresAt)
                    )
                    .when(new ResendVerificationEmailCommand(USER_ID, CORRELATION_ID.toString(), null, null))
                    .expectEventTypes(VerificationTokenGeneratedEvent.class);
        }

        @Test
        @DisplayName("Given already verified user, when ResendVerificationEmailCommand, then EmailAlreadyVerifiedException")
        void cannotResendVerificationEmailWhenAlreadyVerified() {
            String token = "token-123";
            LocalDateTime expiresAt = LocalDateTime.now().plusHours(24);

            fixture()
                    .given(
                            new UserRegisteredEvent(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, UserStatus.NOT_VERIFIED, LocalDateTime.now(), ROLES),
                            new VerificationTokenGeneratedEvent(USER_ID, token, expiresAt),
                            new UserEmailVerifiedEvent(USER_ID, LocalDateTime.now())
                    )
                    .when(new ResendVerificationEmailCommand(USER_ID, CORRELATION_ID.toString(), null, null))
                    .expectException(EmailAlreadyVerifiedException.class);
        }

        @Test
        @DisplayName("Given user not found, when ResendVerificationEmailCommand, then UserNotFoundException")
        void cannotResendVerificationEmailForNonExistentUser() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new ResendVerificationEmailCommand(USER_ID, CORRELATION_ID.toString(), null, null))
                    .expectException(UserNotFoundException.class);
        }

        @Test
        @DisplayName("Given user registered, when resending verification email, then version is 1")
        void usesCorrectVersionWhenResending() {
            String oldToken = "old-token-123";
            LocalDateTime oldExpiresAt = LocalDateTime.now().plusHours(24);

            fixture()
                    .given(
                            new UserRegisteredEvent(USER_ID, FIRST_NAME, LAST_NAME, EMAIL, UserStatus.NOT_VERIFIED, LocalDateTime.now(), ROLES),
                            new VerificationTokenGeneratedEvent(USER_ID, oldToken, oldExpiresAt)
                    )
                    .when(new ResendVerificationEmailCommand(USER_ID, CORRELATION_ID.toString(), null, null))
                    .expectEventTypes(VerificationTokenGeneratedEvent.class)
                    .expectVersion(1);
        }
    }

    private UserCommandBusFixture fixture() {
        return new UserCommandBusFixture();
    }

    /**
     * Test fixture that uses SimpleUserCommandBus to dispatch commands.
     * This ensures that command validation happens before handler execution,
     * matching the production flow.
     * <p>
     * BLACK BOX DESIGN:
     * - Creates its own EventTypeRegistry instance (not static)
     * - Tests are isolated - no shared state
     * - Can run independently without Spring context
     */
    private static class UserCommandBusFixture {
        private static final String TEST_CORRELATION_ID = "test-correlation-id";

        private final EventTypeRegistry eventTypeRegistry = createEventTypeRegistry();
        private final InMemoryEventStore eventStore = new InMemoryEventStore();
        private final InMemoryEventBus eventBus = new InMemoryEventBus();
        private final InMemoryUniqueEmailRepository uniqueEmailRepository = new InMemoryUniqueEmailRepository();
        private final UserCommandHandler commandHandler = new UserCommandHandler(eventStore,
                eventBus,
                uniqueEmailRepository);
        private final SimpleUserCommandBus commandBus = new SimpleUserCommandBus(commandHandler, new LoggingCommandInterceptor());

        private String aggregateId;
        private Exception caughtException;

        UserCommandBusFixture() {
            EventContext.setCorrelationId(TEST_CORRELATION_ID);
        }

        /**
         * Create and configure an EventTypeRegistry for unit tests.
         * Each test gets its own isolated registry instance.
         */
        private static EventTypeRegistry createEventTypeRegistry() {
            EventTypeRegistry registry = new EventTypeRegistry();

            // Register user event types (same as UserEventTypeConfiguration)
            registry.register("user.registered.v1", UserRegisteredEvent.class);
            registry.register("user.verification_token_generated.v1", VerificationTokenGeneratedEvent.class);
            registry.register("user.verification_email_sent.v1", VerificationEmailSentEvent.class);
            registry.register("user.email_verified.v1", UserEmailVerifiedEvent.class);

            return registry;
        }

        UserCommandBusFixture givenNoPriorActivity() {
            eventStore.clear();
            eventBus.clear();
            return this;
        }

        UserCommandBusFixture given(DomainEvent... events) {
            if (events.length > 0) {
                if (events[0] instanceof UserRegisteredEvent registeredEvent) {
                    this.aggregateId = registeredEvent.getUserId();
                }

                eventStore.givenEvents(aggregateId, List.of(events));
            }
            eventBus.clear();
            return this;
        }

        /**
         * Dispatch command through command bus instead of calling handler directly.
         * This ensures validation happens before handler execution.
         */
        UserCommandBusFixture when(Command command) {
            this.caughtException = null;

            try {
                if (!(command instanceof UserCommand)) {
                    throw new IllegalArgumentException("Unknown command: " + command.getClass());
                }
                this.aggregateId = command.getAggregateId();

                commandBus.dispatch(command);
            } catch (Exception e) {
                this.caughtException = e;
            }

            EventContext.setCorrelationId(TEST_CORRELATION_ID);
            return this;
        }

        UserCommandBusFixture expectEvents(DomainEvent... expectedEvents) {
            if (caughtException != null) {
                throw new AssertionError("Expected events but got exception: " + caughtException.getMessage(),
                        caughtException);
            }

            List<DomainEvent> publishedEvents = eventBus.getPublishedEvents();

            if (publishedEvents.size() != expectedEvents.length) {
                throw new AssertionError(
                        String.format("Expected %d events but got %d. Published: %s",
                                expectedEvents.length, publishedEvents.size(), publishedEvents)
                );
            }

            for (int i = 0; i < expectedEvents.length; i++) {
                DomainEvent expected = expectedEvents[i];
                DomainEvent actual = publishedEvents.get(i);

                if (!expected.getClass().equals(actual.getClass())) {
                    throw new AssertionError(
                            String.format("Event %d: Expected %s but got %s",
                                    i, expected.getClass().getSimpleName(), actual.getClass().getSimpleName())
                    );
                }

                compareEvents(expected, actual);
            }

            return this;
        }

        UserCommandBusFixture expectEventTypes(Class<? extends DomainEvent>... expectedEventTypes) {
            if (caughtException != null) {
                throw new AssertionError("Expected events but got exception: " + caughtException.getMessage(),
                        caughtException);
            }

            List<DomainEvent> publishedEvents = eventBus.getPublishedEvents();

            if (publishedEvents.size() != expectedEventTypes.length) {
                throw new AssertionError(
                        String.format("Expected %d events but got %d. Published: %s",
                                expectedEventTypes.length, publishedEvents.size(), publishedEvents)
                );
            }

            for (int i = 0; i < expectedEventTypes.length; i++) {
                Class<? extends DomainEvent> expectedType = expectedEventTypes[i];
                DomainEvent actual = publishedEvents.get(i);

                if (!expectedType.isInstance(actual)) {
                    throw new AssertionError(
                            String.format("Event %d: Expected %s but got %s",
                                    i, expectedType.getSimpleName(), actual.getClass().getSimpleName())
                    );
                }
            }

            return this;
        }

        void expectException(Class<? extends Exception> exceptionClass) {
            if (caughtException == null) {
                throw new AssertionError("Expected exception " + exceptionClass.getSimpleName() + " but none was thrown");
            }

            if (!exceptionClass.isInstance(caughtException)) {
                throw new AssertionError(
                        String.format("Expected %s but got %s: %s",
                                exceptionClass.getSimpleName(),
                                caughtException.getClass().getSimpleName(),
                                caughtException.getMessage()),
                        caughtException
                );
            }
        }

        void expectVersion(long expectedVersion) {
            Long actualVersion = eventStore.getLastSavedVersion(aggregateId);
            if (actualVersion == null) {
                throw new AssertionError("No version recorded for aggregate " + aggregateId);
            }
            if (!actualVersion.equals(expectedVersion)) {
                throw new AssertionError(
                        String.format("Expected version %d but got %d", expectedVersion, actualVersion)
                );
            }
        }

        private void compareEvents(DomainEvent expected, DomainEvent actual) {
            switch (Objects.requireNonNull(expected)) {
                case UserRegisteredEvent exp -> {
                    UserRegisteredEvent act = (UserRegisteredEvent) actual;
                    assertEqual("userId", exp.getUserId(), act.getUserId());
                    assertEqual("firstName", exp.getFirstName(), act.getFirstName());
                    assertEqual("lastName", exp.getLastName(), act.getLastName());
                    assertEqual("email", exp.getEmail(), act.getEmail());
                    assertEqual("status", exp.getStatus(), act.getStatus());
                }
                case VerificationTokenGeneratedEvent exp -> {
                    VerificationTokenGeneratedEvent act = (VerificationTokenGeneratedEvent) actual;
                    assertEqual("userId", exp.getUserId(), act.getUserId());
                    if (exp.getToken() != null) {
                        assertEqual("token", exp.getToken(), act.getToken());
                    } else {
                        if (act.getToken() == null || act.getToken().isBlank()) {
                            throw new AssertionError("Token should be generated but is null or blank");
                        }
                    }
                    if (exp.getExpiresAt() != null) {
                        assertEqual("expiresAt", exp.getExpiresAt(), act.getExpiresAt());
                    } else {
                        if (act.getExpiresAt() == null) {
                            throw new AssertionError("ExpiresAt should be set but is null");
                        }
                        if (act.getExpiresAt().isBefore(java.time.LocalDateTime.now())) {
                            throw new AssertionError("Token should expire in the future but expires at: " + act.getExpiresAt());
                        }
                    }
                }
                case UserEmailVerifiedEvent exp -> {
                    UserEmailVerifiedEvent act = (UserEmailVerifiedEvent) actual;
                    assertEqual("userId", exp.getUserId(), act.getUserId());
                    if (exp.getVerifiedAt() != null) {
                        assertEqual("verifiedAt", exp.getVerifiedAt(), act.getVerifiedAt());
                    }
                }
                default -> throw new IllegalArgumentException("Unknown event type: " + expected.getClass());
            }
        }

        private void assertEqual(String fieldName, Object expected, Object actual) {
            if (expected == null && actual == null) return;
            if (expected == null || !expected.equals(actual)) {
                throw new AssertionError(
                        String.format("Event field '%s': expected <%s> but got <%s>", fieldName, expected, actual)
                );
            }
        }
    }

    /**
     * In-memory implementation of EventStore for testing.
     */
    private static class InMemoryEventStore implements EventStore<String> {
        private final java.util.Map<String, List<DomainEvent>> eventsByAggregate = new java.util.HashMap<>();
        private final java.util.Map<String, Long> versionsByAggregate = new java.util.HashMap<>();

        void givenEvents(String aggregateId, List<DomainEvent> events) {
            eventsByAggregate.put(aggregateId, new java.util.ArrayList<>(events));
        }

        void clear() {
            eventsByAggregate.clear();
            versionsByAggregate.clear();
        }

        Long getLastSavedVersion(String aggregateId) {
            return versionsByAggregate.get(aggregateId);
        }

        @Override
        public List<DomainEvent> getEventsForAggregate(String aggregateId) {
            return eventsByAggregate.getOrDefault(aggregateId, java.util.Collections.emptyList());
        }

        @Override
        public List<DomainEvent> getEventsForAggregate(String aggregateId, long fromVersion) {
            return eventsByAggregate.getOrDefault(aggregateId, java.util.Collections.emptyList());
        }

        @Override
        public void saveEvents(String aggregateId, List<DomainEvent> events, long expectedVersion) {
            List<DomainEvent> existingEvents = eventsByAggregate.computeIfAbsent(
                    aggregateId, k -> new java.util.ArrayList<>()
            );
            existingEvents.addAll(events);
            versionsByAggregate.put(aggregateId, expectedVersion);
        }

        @Override
        public List<DomainEvent> getEventsByGlobalSequence(long fromSequence, long toSequence) {
            // For test purposes, return all events (in-memory store doesn't track global sequence)
            return eventsByAggregate.values().stream()
                    .flatMap(List::stream)
                    .toList();
        }

        @Override
        public long getLatestGlobalSequence() {
            // For test purposes, return total event count
            return eventsByAggregate.values().stream()
                    .mapToLong(List::size)
                    .sum();
        }

        @Override
        public Long getGlobalSequenceByEventId(String eventId) {
            // For test purposes, find event by ID and return a mock sequence
            for (List<DomainEvent> events : eventsByAggregate.values()) {
                for (int i = 0; i < events.size(); i++) {
                    if (events.get(i).getEventId().equals(eventId)) {
                        return (long) (i + 1); // Simple sequential numbering
                    }
                }
            }
            return null; // Event not found
        }
    }

    /**
     * In-memory implementation of EventBus for testing.
     */
    private static class InMemoryEventBus implements EventBus {

        private final List<DomainEvent> publishedEvents = new java.util.ArrayList<>();

        void clear() {
            publishedEvents.clear();
        }

        List<DomainEvent> getPublishedEvents() {
            return new java.util.ArrayList<>(publishedEvents);
        }

        @Override
        public void publish(DomainEvent event) {
            publishedEvents.add(event);
        }

        @Override
        public void subscribe(Class<? extends DomainEvent> eventType, EventHandler<?> handler) {
        }
    }

    private static class InMemoryUniqueEmailRepository implements UniqueEmailRepository {

        private final java.util.Set<UserEmail> emails = new java.util.HashSet<>();

        @Override
        public boolean existsByEmail(String email) {
            return false;
        }

        @Override
        public void save(UserEmail userEmail) {
            emails.add(userEmail);
        }

        @Override
        public void deleteAll() {
            emails.clear();
        }
    }
}
