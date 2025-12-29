package com.hsamid.bikerental.user.integration;

import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.domain.EventStore;
import com.hsamid.bikerental.common.valueobjects.user.UserStatus;
import com.hsamid.bikerental.user.command.api.UserCommandController;
import com.hsamid.bikerental.user.command.domain.events.UserRegisteredEvent;
import com.hsamid.bikerental.user.query.readmodel.UserReadModel;
import com.hsamid.bikerental.user.query.repository.UserReadRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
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
 * Integration test for UserCommandController.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@Testcontainers
@DisplayName("User Command Controller Integration Tests")
class UserCommandControllerIntegrationTest {

    // ✅ PostgreSQL container for event store
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("bikerental_test")
            .withUsername("test")
            .withPassword("test");

    // ✅ MongoDB container for read models
    @Container
    static MongoDBContainer mongodb = new MongoDBContainer("mongo:7.0")
            .withExposedPorts(27017);

    // ✅ Redis container for idempotency cache
    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine")
            .withExposedPorts(6379);

    /**
     * Configure Spring to use Testcontainers.
     */
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        // PostgreSQL
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);

        // MongoDB
        registry.add("spring.data.mongodb.uri", mongodb::getReplicaSetUrl);

        // Redis
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", redis::getFirstMappedPort);

        // Idempotency configuration
        registry.add("idempotency.cache-type", () -> "redis");
        registry.add("idempotency.ttl", () -> "PT1H");
    }

    @Autowired
    private WebTestClient webTestClient;

    @Autowired
    private EventStore<String> eventStore;

    @Autowired
    private UserReadRepository userReadRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final String MEDIA_TYPE_V1 = UserCommandController.MEDIA_TYPE_V1;

    @BeforeEach
    void setUp() {
        // Clean up before each test - both event store (PostgreSQL) and read model (MongoDB)
        jdbcTemplate.execute("DELETE FROM event_store");
        userReadRepository.deleteAll();
    }

    @Test
    @DisplayName("Register user creates event and updates read model")
    void registerUserSuccessfully() {
        // Given: Valid user registration request
        String userId = UUID.randomUUID().toString();
        String requestBody = String.format("""
            {
              "userId": "%s",
              "firstName": "John",
              "lastName": "Doe",
              "email": "john.doe@example.com",
              "password": "SecurePassword123"
            }
            """, userId);

        String correlationId = UUID.randomUUID().toString();

        // When: POST /api/users
        UserCommandController.UserRegistrationResponse response = webTestClient.post()
                .uri("/api/users")
                .header("X-Correlation-ID", correlationId)
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().exists("Location")
                .expectBody(UserCommandController.UserRegistrationResponse.class)
                .returnResult()
                .getResponseBody();

        // Then: Response should contain user ID
        assertThat(response).isNotNull();
        assertThat(response.userId()).isEqualTo(userId);
        assertThat(response.message()).contains("email has been sent");

        // Then: Event should be stored in event store
        List<DomainEvent> events = eventStore.getEventsForAggregate(userId);
        assertThat(events).hasSize(2); // UserRegisteredEvent + VerificationTokenGeneratedEvent

        UserRegisteredEvent event = (UserRegisteredEvent) events.getFirst();
        assertThat(event.getUserId()).isEqualTo(userId);
        assertThat(event.getFirstName()).isEqualTo("John");
        assertThat(event.getLastName()).isEqualTo("Doe");
        assertThat(event.getEmail()).isEqualTo("john.doe@example.com");

        // Then: Read model should be updated via projection (eventually consistent)
        await()
                .atMost(Duration.ofSeconds(5))
                .pollInterval(Duration.ofMillis(100))
                .untilAsserted(() -> {
                    UserReadModel readModel = userReadRepository.findByUserId(userId).orElse(null);
                    assertThat(readModel).isNotNull();
                    assertThat(readModel.getFirstName()).isEqualTo("John");
                    assertThat(readModel.getLastName()).isEqualTo("Doe");
                    assertThat(readModel.getEmail()).isEqualTo("john.doe@example.com");
                    assertThat(readModel.getStatus()).isEqualTo(UserStatus.NOT_VERIFIED);
                    assertThat(readModel.getVerificationToken()).isNotNull();
                });
    }

    @Test
    @DisplayName("Register multiple users with different emails")
    void registerMultipleUsers() {
        // Register three users
        String[][] users = {
                {"alice@example.com", "Alice", "Smith"},
                {"bob@example.com", "Bob", "Johnson"},
                {"charlie@example.com", "Charlie", "Williams"}
        };

        for (String[] user : users) {
            String userId = UUID.randomUUID().toString();
            String requestBody = String.format("""
                {
                  "userId": "%s",
                  "firstName": "%s",
                  "lastName": "%s",
                  "email": "%s",
                  "password": "Password123"
                }
                """, userId, user[1], user[2], user[0]);

            UserCommandController.UserRegistrationResponse response = webTestClient.post()
                    .uri("/api/users")
                    .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                    .bodyValue(requestBody)
                    .exchange()
                    .expectStatus().isCreated()
                    .expectBody(UserCommandController.UserRegistrationResponse.class)
                    .returnResult()
                    .getResponseBody();

            assertThat(response).isNotNull();
            assertThat(response.userId()).isEqualTo(userId);
        }

        // Then: All users should be in read model
        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    List<UserReadModel> allUsers = userReadRepository.findAll();
                    assertThat(allUsers).hasSize(3);

                    // Verify all have NOT_VERIFIED status
                    assertThat(allUsers)
                            .allMatch(u -> u.getStatus() == UserStatus.NOT_VERIFIED)
                            .allMatch(u -> u.getVerificationToken() != null);
                });
    }

    @Test
    @DisplayName("Register user with idempotency key returns same user ID")
    void registerUserWithIdempotency() {
        String idempotencyKey = UUID.randomUUID().toString();
        String userId = UUID.randomUUID().toString();

        String requestBody = String.format("""
            {
              "userId": "%s",
              "firstName": "Jane",
              "lastName": "Doe",
              "email": "jane.doe@example.com",
              "password": "SecurePassword123"
            }
            """, userId);

        // First request
        UserCommandController.UserRegistrationResponse response1 = webTestClient.post()
                .uri("/api/users")
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(UserCommandController.UserRegistrationResponse.class)
                .returnResult()
                .getResponseBody();

        assertThat(response1).isNotNull();
        assertThat(response1.userId()).isEqualTo(userId);

        // Second request with SAME idempotency key (should return cached response)
        UserCommandController.UserRegistrationResponse response2 = webTestClient.post()
                .uri("/api/users")
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(UserCommandController.UserRegistrationResponse.class)
                .returnResult()
                .getResponseBody();

        assertThat(response2).isNotNull();
        assertThat(response2.userId()).isEqualTo(userId);

        // Verify same user ID (idempotency)
        assertThat(response1.userId()).isEqualTo(response2.userId());

        // Verify only ONE user was created in read model
        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    List<UserReadModel> allUsers = userReadRepository.findAll();
                    assertThat(allUsers).hasSize(1);
                    assertThat(allUsers.getFirst().getUserId()).isEqualTo(userId);
                });

        List<DomainEvent> events = eventStore.getEventsForAggregate(userId);
        assertThat(events).hasSize(2);
    }

    @Test
    @DisplayName("Register user with invalid idempotency key format returns 400")
    void registerUserWithInvalidIdempotencyKey() {
        String userId = UUID.randomUUID().toString();
        String requestBody = String.format("""
            {
              "userId": "%s",
              "firstName": "John",
              "lastName": "Doe",
              "email": "john@example.com",
              "password": "Password123"
            }
            """, userId);

        webTestClient.post()
                .uri("/api/users")
                .header("Idempotency-Key", "not-a-valid-uuid")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Invalid Idempotency Key");
    }

    @Test
    @DisplayName("Register user with blank userId returns 400")
    void registerUserWithBlankUserId() {
        String requestBody = """
            {
              "userId": "",
              "firstName": "John",
              "lastName": "Doe",
              "email": "john@example.com",
              "password": "Password123"
            }
            """;

        webTestClient.post()
                .uri("/api/users")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("Register user with blank firstName returns 400")
    void registerUserWithBlankFirstName() {
        String userId = UUID.randomUUID().toString();
        String requestBody = String.format("""
            {
              "userId": "%s",
              "firstName": "",
              "lastName": "Doe",
              "email": "john@example.com",
              "password": "Password123"
            }
            """, userId);

        webTestClient.post()
                .uri("/api/users")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("Register user with blank email returns 400")
    void registerUserWithBlankEmail() {
        String userId = UUID.randomUUID().toString();
        String requestBody = String.format("""
            {
              "userId": "%s",
              "firstName": "John",
              "lastName": "Doe",
              "email": "",
              "password": "Password123"
            }
            """, userId);

        webTestClient.post()
                .uri("/api/users")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("Register user with short password returns 400")
    void registerUserWithShortPassword() {
        String userId = UUID.randomUUID().toString();
        String requestBody = String.format("""
            {
              "userId": "%s",
              "firstName": "John",
              "lastName": "Doe",
              "email": "john@example.com",
              "password": "short"
            }
            """, userId);

        webTestClient.post()
                .uri("/api/users")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("Register user without idempotency key works correctly")
    void registerUserWithoutIdempotencyKey() {
        String userId = UUID.randomUUID().toString();
        String requestBody = String.format("""
            {
              "userId": "%s",
              "firstName": "Michael",
              "lastName": "Brown",
              "email": "michael.brown@example.com",
              "password": "StrongPassword456"
            }
            """, userId);

        UserCommandController.UserRegistrationResponse response = webTestClient.post()
                .uri("/api/users")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(UserCommandController.UserRegistrationResponse.class)
                .returnResult()
                .getResponseBody();

        assertThat(response).isNotNull();
        assertThat(response.userId()).isEqualTo(userId);

        // Verify read model
        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    UserReadModel readModel = userReadRepository.findByUserId(userId).orElse(null);
                    assertThat(readModel).isNotNull();
                    assertThat(readModel.getFirstName()).isEqualTo("Michael");
                    assertThat(readModel.getLastName()).isEqualTo("Brown");
                });
    }

    @Test
    @DisplayName("Register user with correlation ID includes it in events")
    void registerUserWithCorrelationId() {
        String correlationId = "test-correlation-" + UUID.randomUUID();
        String userId = UUID.randomUUID().toString();

        String requestBody = String.format("""
            {
              "userId": "%s",
              "firstName": "Sarah",
              "lastName": "Connor",
              "email": "sarah.connor@example.com",
              "password": "TerminatorT800"
            }
            """, userId);

        UserCommandController.UserRegistrationResponse response = webTestClient.post()
                .uri("/api/users")
                .header("X-Correlation-ID", correlationId)
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(UserCommandController.UserRegistrationResponse.class)
                .returnResult()
                .getResponseBody();

        assertThat(response).isNotNull();

        // Verify event contains correlation ID
        List<DomainEvent> events = eventStore.getEventsForAggregate(userId);
        assertThat(events).isNotEmpty();

        UserRegisteredEvent event = (UserRegisteredEvent) events.getFirst();
        assertThat(event.getCorrelationId()).isEqualTo(correlationId);
    }

    @Test
    @DisplayName("Register user with duplicate userId throws business exception")
    void registerUserWithDuplicateUserId() {
        String userId = UUID.randomUUID().toString();

        // First registration
        String requestBody1 = String.format("""
            {
              "userId": "%s",
              "firstName": "John",
              "lastName": "Doe",
              "email": "john@example.com",
              "password": "Password123"
            }
            """, userId);

        webTestClient.post()
                .uri("/api/users")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody1)
                .exchange()
                .expectStatus().isCreated();

        // Wait for event to be processed
        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    assertThat(userReadRepository.findByUserId(userId)).isPresent();
                });

        // Second registration with SAME userId (should fail)
        String requestBody2 = String.format("""
            {
              "userId": "%s",
              "firstName": "Jane",
              "lastName": "Smith",
              "email": "jane@example.com",
              "password": "Password456"
            }
            """, userId);

        webTestClient.post()
                .uri("/api/users")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody2)
                .exchange()
                .expectStatus().isEqualTo(422) // Unprocessable Entity (Business Exception)
                .expectBody()
                .jsonPath("$.title").exists();
    }
}
