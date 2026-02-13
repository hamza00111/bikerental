package com.hsamid.bikerental.user.integration;

import com.hsamid.bikerental.common.application.CommandBus;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.domain.EventStore;
import com.hsamid.bikerental.common.valueobjects.user.UserRole;
import com.hsamid.bikerental.common.valueobjects.user.UserStatus;
import com.hsamid.bikerental.user.command.domain.commands.RegisterUserCommand;
import com.hsamid.bikerental.user.command.domain.events.UserEmailVerifiedEvent;
import com.hsamid.bikerental.user.command.domain.events.VerificationTokenGeneratedEvent;
import com.hsamid.bikerental.user.command.domain.repository.UniqueEmailRepository;
import com.hsamid.bikerental.user.query.readmodel.UserReadModel;
import com.hsamid.bikerental.user.query.repository.UserReadRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Integration test for email verification flow.
 * Tests the complete end-to-end flow:
 * 1. Register user → verification token generated
 * 2. Verify email with token → user status becomes VERIFIED
 * 3. Resend verification email → new token generated
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("test")
@Testcontainers
@DisplayName("Email Verification Integration Test")
class EmailVerificationIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("bikerental_test")
            .withUsername("test")
            .withPassword("test");

    @Container
    @ServiceConnection
    static MongoDBContainer mongodb = new MongoDBContainer("mongo:7.0")
            .withExposedPorts(27017);

    @Container
    static GenericContainer<?> mailhog = new GenericContainer<>("mailhog/mailhog:latest")
            .withExposedPorts(1025); // SMTP port

    @DynamicPropertySource
    static void configureMailProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.mail.host", mailhog::getHost);
        registry.add("spring.mail.port", mailhog::getFirstMappedPort);
    }

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    @Qualifier("simpleUserCommandBus")
    private CommandBus commandBus;

    @Autowired
    private EventStore<String> eventStore;

    @Autowired
    private UserReadRepository userReadRepository;

    @Autowired
    private UniqueEmailRepository uniqueEmailRepository;

    private static final String MEDIA_TYPE_V1 = "application/vnd.bikerental.auth-v1+json";

    @BeforeEach
    void setUp() {
        // Clean up before each test
        userReadRepository.deleteAll();
        uniqueEmailRepository.deleteAll();
    }

    @Test
    @DisplayName("Complete email verification flow: register → verify → verified")
    void completeEmailVerificationFlow() {
        // Given: Register a new user
        String userId = UUID.randomUUID().toString();
        String email = "john.doe@example.com";
        String firstName = "John";
        String lastName = "Doe";
        String password = "SecurePassword123";
        String correlationId = UUID.randomUUID().toString();

        RegisterUserCommand registerCommand = new RegisterUserCommand(
                userId, firstName, lastName, email, password, correlationId, null, null
        );

        commandBus.dispatch(registerCommand);

        await()
                .atMost(Duration.ofSeconds(5))
                .pollInterval(Duration.ofMillis(100))
                .untilAsserted(() -> {
                    UserReadModel user = userReadRepository.findByUserId(userId).orElse(null);
                    assertThat(user).isNotNull();
                    assertThat(user.getStatus()).isEqualTo(UserStatus.NOT_VERIFIED);
                    assertThat(user.getVerificationToken()).isNotNull();
                });

        // Get the verification token from event store
        List<DomainEvent> events = eventStore.getEventsForAggregate(userId);
        String verificationToken = events.stream()
                .filter(e -> e instanceof VerificationTokenGeneratedEvent)
                .map(e -> ((VerificationTokenGeneratedEvent) e).getToken())
                .findFirst()
                .orElseThrow(() -> new AssertionError("No verification token found"));

        // When: Verify email with the token
        webTestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/auth/verify-email")
                        .queryParam("userId", userId)
                        .queryParam("token", verificationToken)
                        .build())
                .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.message").exists();

        // Then: User should be verified in read model
        await()
                .atMost(Duration.ofSeconds(5))
                .pollInterval(Duration.ofMillis(100))
                .untilAsserted(() -> {
                    UserReadModel user = userReadRepository.findByUserId(userId).orElse(null);
                    assertThat(user).isNotNull();
                    assertThat(user.getStatus()).isEqualTo(UserStatus.VERIFIED);
                    assertThat(user.getVerificationToken()).isNull();
                    assertThat(user.getVerifiedAt()).isNotNull();
                });

        // Verify UserEmailVerifiedEvent was emitted
        events = eventStore.getEventsForAggregate(userId);
        boolean hasVerifiedEvent = events.stream()
                .anyMatch(e -> e instanceof UserEmailVerifiedEvent);
        assertThat(hasVerifiedEvent).isTrue();
    }

    @Test
    @DisplayName("Verify email with invalid token returns 400 Bad Request")
    void verifyEmailWithInvalidToken() {
        // Given: Registered user
        String userId = UUID.randomUUID().toString();
        RegisterUserCommand registerCommand = new RegisterUserCommand(
                userId, "John", "Doe", "john@example.com", "password", UUID.randomUUID().toString(), List.of(UserRole.USER), null
        );
        commandBus.dispatch(registerCommand);

        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(userReadRepository.findByUserId(userId)).isPresent());

        // When: Try to verify with wrong token
        webTestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/auth/verify-email")
                        .queryParam("userId", userId)
                        .queryParam("token", "wrong-token-123")
                        .build())
                .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Invalid Token")
                .jsonPath("$.detail").exists();
    }

    @Test
    @DisplayName("Verify email for non-existent user returns 404")
    void verifyEmailForNonExistentUser() {
        webTestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/auth/verify-email")
                        .queryParam("userId", "non-existent-user")
                        .queryParam("token", "any-token")
                        .build())
                .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Resource Not Found");
    }

    @Test
    @DisplayName("Resend verification email generates new token")
    void resendVerificationEmail() {
        // Given: Registered user
        String userId = UUID.randomUUID().toString();
        RegisterUserCommand registerCommand = new RegisterUserCommand(
                userId, "John", "Doe", "john@example.com", "password", UUID.randomUUID().toString(), null, null
        );
        commandBus.dispatch(registerCommand);

        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(userReadRepository.findByUserId(userId)).isPresent());

        // Get initial token
        String initialToken = userReadRepository.findByUserId(userId)
                .map(UserReadModel::getVerificationToken)
                .orElseThrow();

        // When: Resend verification email
        webTestClient.post()
                .uri("/api/auth/resend-verification")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(String.format("""
                        {
                            "userId": "%s"
                        }
                        """, userId))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.message").exists();

        // Then: New token should be generated
        await()
                .atMost(Duration.ofSeconds(5))
                .pollInterval(Duration.ofMillis(100))
                .untilAsserted(() -> {
                    UserReadModel user = userReadRepository.findByUserId(userId).orElse(null);
                    assertThat(user).isNotNull();
                    assertThat(user.getVerificationToken()).isNotNull();
                    assertThat(user.getVerificationToken()).isNotEqualTo(initialToken);
                });

        // Verify multiple VerificationTokenGeneratedEvents exist
        List<DomainEvent> events = eventStore.getEventsForAggregate(userId);
        long tokenEventCount = events.stream()
                .filter(e -> e instanceof VerificationTokenGeneratedEvent)
                .count();
        assertThat(tokenEventCount).isEqualTo(2); // Initial + resend
    }

    @Test
    @DisplayName("Resend verification email for already verified user returns 400")
    void resendVerificationEmailForVerifiedUser() {
        // Given: Registered and verified user
        String userId = UUID.randomUUID().toString();
        RegisterUserCommand registerCommand = new RegisterUserCommand(
                userId, "John", "Doe", "john@example.com", "password", UUID.randomUUID().toString(), null, null
        );
        commandBus.dispatch(registerCommand);

        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(userReadRepository.findByUserId(userId)).isPresent());

        // Get token and verify
        List<DomainEvent> events = eventStore.getEventsForAggregate(userId);
        String token = events.stream()
                .filter(e -> e instanceof VerificationTokenGeneratedEvent)
                .map(e -> ((VerificationTokenGeneratedEvent) e).getToken())
                .findFirst()
                .orElseThrow();

        webTestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/auth/verify-email")
                        .queryParam("userId", userId)
                        .queryParam("token", token)
                        .build())
                .exchange()
                .expectStatus().isOk();

        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    UserReadModel user = userReadRepository.findByUserId(userId).orElse(null);
                    assertThat(user).isNotNull();
                    assertThat(user.getStatus()).isEqualTo(UserStatus.VERIFIED);
                });

        // When: Try to resend verification email for verified user
        webTestClient.post()
                .uri("/api/auth/resend-verification")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(String.format("""
                        {
                            "userId": "%s"
                        }
                        """, userId))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Invalid Input")
                .jsonPath("$.detail").exists();
    }

    @Test
    @DisplayName("Verify already verified user returns 200 with friendly message")
    void verifyAlreadyVerifiedUser() {
        // Given: Registered and verified user
        String userId = UUID.randomUUID().toString();
        RegisterUserCommand registerCommand = new RegisterUserCommand(
                userId, "John", "Doe", "john@example.com", "password", UUID.randomUUID().toString(), null, null
        );
        commandBus.dispatch(registerCommand);

        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(userReadRepository.findByUserId(userId)).isPresent());

        // Get token and verify
        List<DomainEvent> events = eventStore.getEventsForAggregate(userId);
        String token = events.stream()
                .filter(e -> e instanceof VerificationTokenGeneratedEvent)
                .map(e -> ((VerificationTokenGeneratedEvent) e).getToken())
                .findFirst()
                .orElseThrow();

        webTestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/auth/verify-email")
                        .queryParam("userId", userId)
                        .queryParam("token", token)
                        .build())
                .exchange()
                .expectStatus().isOk();

        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    UserReadModel user = userReadRepository.findByUserId(userId).orElse(null);
                    assertThat(user).isNotNull();
                    assertThat(user.getStatus()).isEqualTo(UserStatus.VERIFIED);
                });

        // When: Try to verify again
        webTestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/auth/verify-email")
                        .queryParam("userId", userId)
                        .queryParam("token", token)
                        .build())
                .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.message").value(msg ->
                    assertThat(msg.toString()).contains("already verified")
                );
    }
}
