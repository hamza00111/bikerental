package com.hsamid.bikerental.user.integration;

import com.hsamid.bikerental.common.messaging.EventBus;
import com.hsamid.bikerental.common.messaging.EventContext;
import com.hsamid.bikerental.common.messaging.EventHandler;
import com.hsamid.bikerental.common.messaging.dlq.DLQStatus;
import com.hsamid.bikerental.common.valueobjects.user.UserRole;
import com.hsamid.bikerental.common.valueobjects.user.UserStatus;
import com.hsamid.bikerental.user.query.dlq.UserFailedProjection;
import com.hsamid.bikerental.user.query.dlq.UserFailedProjectionRepository;
import com.hsamid.bikerental.user.command.domain.events.UserRegisteredEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Integration tests for user projection failure handling with DLQ and retry logic.
 * Tests the ResilientEventBus behavior with user-specific events and DLQ.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@DisplayName("User Projection Failure Integration Tests")
class ProjectionFailureIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("bikerental_test")
            .withUsername("test")
            .withPassword("test");

    @Container
    static MongoDBContainer mongodb = new MongoDBContainer("mongo:7.0")
            .withExposedPorts(27017);

    @Container
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine")
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.data.mongodb.uri", mongodb::getReplicaSetUrl);
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", redis::getFirstMappedPort);

        // Faster retry for testing
        registry.add("projection.retry.max-attempts", () -> "3");
        registry.add("projection.retry.initial-backoff", () -> "50");
        registry.add("projection.retry.backoff-multiplier", () -> "2.0");
    }

    @Autowired
    @Qualifier("userEventBus")
    private EventBus eventBus;

    @Autowired
    private UserFailedProjectionRepository dlqRepository;

    @Autowired
    private com.hsamid.bikerental.common.domain.EventStore<String> eventStore;

    @BeforeEach
    void setUp() {
        // Clear all event handlers from previous tests
        if (eventBus instanceof com.hsamid.bikerental.common.messaging.ResilientEventBus) {
            ((com.hsamid.bikerental.common.messaging.ResilientEventBus) eventBus).clearHandlers();
        }

        // Clean DLQ before each test
        dlqRepository.deleteAll();

        // Wait a bit to ensure cleanup is complete
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Test
    @DisplayName("Transient failure should retry and eventually succeed")
    void transientFailureRetriesAndSucceeds() {
        // Given: Handler that fails twice then succeeds
        AtomicInteger attemptCount = new AtomicInteger(0);
        TestEventHandler handler = new TestEventHandler() {
            @Override
            public void handle(UserRegisteredEvent event) {
                int attempt = attemptCount.incrementAndGet();
                if (attempt <= 2) {
                    throw new QueryTimeoutException("Temporary timeout (attempt " + attempt + ")");
                }
            }
        };

        // Subscribe handler
        eventBus.subscribe(UserRegisteredEvent.class, handler);

        // When: Publish event
        UserRegisteredEvent event = createTestEvent();
        eventBus.publish(event);

        // Then: Should retry and eventually succeed (no DLQ entry for this specific event)
        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    assertThat(attemptCount.get()).isGreaterThanOrEqualTo(3);
                    Optional<UserFailedProjection> dlqEntry = dlqRepository.findByEventId(event.getEventId());
                    assertThat(dlqEntry).isEmpty();
                });
    }

    @Test
    @DisplayName("All failures should be retried and go to DLQ after max attempts")
    void allFailuresRetriedThenDLQ() {
        // Given: Handler that always throws exception
        AtomicInteger attemptCount = new AtomicInteger(0);
        TestEventHandler handler = new TestEventHandler() {
            @Override
            public void handle(UserRegisteredEvent event) {
                attemptCount.incrementAndGet();
                throw new IllegalStateException("Invalid state - cannot process");
            }
        };

        eventBus.subscribe(UserRegisteredEvent.class, handler);

        // When: Publish event
        UserRegisteredEvent event = createTestEvent();
        eventBus.publish(event);

        // Then: Should retry 3 times then go to DLQ
        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    assertThat(attemptCount.get()).isEqualTo(3); // max-attempts = 3

                    Optional<UserFailedProjection> failureOpt = dlqRepository.findByEventId(event.getEventId());
                    assertThat(failureOpt).isPresent();

                    UserFailedProjection failure = failureOpt.get();
                    assertThat(failure.getEventId()).isEqualTo(event.getEventId());
                    assertThat(failure.getEventType()).isEqualTo(UserRegisteredEvent.class.getName());
                    assertThat(failure.getStatus()).isEqualTo(DLQStatus.PENDING);
                    assertThat(failure.getErrorMessage()).contains("Invalid state");
                    assertThat(failure.getHandlerName()).contains("ProjectionFailureIntegrationTest");
                    assertThat(failure.getGlobalSequence()).isNotNull();
                    assertThat(failure.getRetryCount()).isEqualTo(3);
                });
    }

    @Test
    @DisplayName("Max retries exceeded should send event to DLQ")
    void maxRetriesExceededSendsToDLQ() {
        // Given: Handler that always fails with transient error
        AtomicInteger attemptCount = new AtomicInteger(0);
        TestEventHandler handler = new TestEventHandler() {
            @Override
            public void handle(UserRegisteredEvent event) {
                attemptCount.incrementAndGet();
                throw new QueryTimeoutException("Always timeout");
            }
        };

        eventBus.subscribe(UserRegisteredEvent.class, handler);

        // When: Publish event
        UserRegisteredEvent event = createTestEvent();
        eventBus.publish(event);

        // Then: Should retry max times then go to DLQ
        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    assertThat(attemptCount.get()).isEqualTo(3); // max-attempts = 3

                    Optional<UserFailedProjection> failureOpt = dlqRepository.findByEventId(event.getEventId());
                    assertThat(failureOpt).isPresent();

                    UserFailedProjection failure = failureOpt.get();
                    assertThat(failure.getEventId()).isEqualTo(event.getEventId());
                    assertThat(failure.getRetryCount()).isEqualTo(3);
                    assertThat(failure.getStatus()).isEqualTo(DLQStatus.PENDING);
                });
    }

    @Test
    @DisplayName("Multiple handlers: one fails, others succeed")
    void multipleHandlersOneFailsOthersSucceed() {
        // Given: Three handlers - one fails, two succeed
        AtomicInteger handler1Calls = new AtomicInteger(0);
        AtomicInteger handler2Calls = new AtomicInteger(0);
        AtomicInteger handler3Calls = new AtomicInteger(0);

        TestEventHandler successHandler1 = new TestEventHandler() {
            @Override
            public void handle(UserRegisteredEvent event) {
                handler1Calls.incrementAndGet();
            }
        };

        TestEventHandler failingHandler = new TestEventHandler() {
            @Override
            public void handle(UserRegisteredEvent event) {
                handler2Calls.incrementAndGet();
                throw new IllegalStateException("Handler 2 fails");
            }
        };

        TestEventHandler successHandler2 = new TestEventHandler() {
            @Override
            public void handle(UserRegisteredEvent event) {
                handler3Calls.incrementAndGet();
            }
        };

        eventBus.subscribe(UserRegisteredEvent.class, successHandler1);
        eventBus.subscribe(UserRegisteredEvent.class, failingHandler);
        eventBus.subscribe(UserRegisteredEvent.class, successHandler2);

        // When: Publish event
        UserRegisteredEvent event = createTestEvent();
        eventBus.publish(event);

        // Then: Both successful handlers should execute once, failing handler retries 3 times then goes to DLQ
        await()
                .atMost(Duration.ofSeconds(3))
                .untilAsserted(() -> {
                    assertThat(handler1Calls.get()).isEqualTo(1);
                    assertThat(handler2Calls.get()).isEqualTo(3); // Retried 3 times (max-attempts)
                    assertThat(handler3Calls.get()).isEqualTo(1);

                    // Only failing handler should be in DLQ (1 entry for the failing handler)
                    Optional<UserFailedProjection> failureOpt = dlqRepository.findByEventId(event.getEventId());
                    assertThat(failureOpt).isPresent();
                    assertThat(failureOpt.get().getErrorMessage()).contains("Handler 2 fails");
                });
    }

    @Test
    @DisplayName("DLQ entry should contain complete event data for replay")
    void dlqEntryContainsCompleteEventData() {
        // Given: Failing handler
        TestEventHandler handler = new TestEventHandler() {
            @Override
            public void handle(UserRegisteredEvent event) {
                throw new NullPointerException("NPE in handler");
            }
        };

        eventBus.subscribe(UserRegisteredEvent.class, handler);

        // When: Publish event with specific data
        UserRegisteredEvent event = createTestEvent();
        eventBus.publish(event);

        // Then: DLQ entry should contain all event details
        await()
                .atMost(Duration.ofSeconds(3))
                .untilAsserted(() -> {
                    Optional<UserFailedProjection> failureOpt = dlqRepository.findByEventId(event.getEventId());
                    assertThat(failureOpt).isPresent();

                    UserFailedProjection failure = failureOpt.get();

                    // Verify event metadata
                    assertThat(failure.getEventId()).isEqualTo(event.getEventId());
                    assertThat(failure.getAggregateId()).isEqualTo(event.getAggregateId());
                    assertThat(failure.getCorrelationId()).isEqualTo(event.getCorrelationId());
                    assertThat(failure.getEventType()).isEqualTo(UserRegisteredEvent.class.getName());

                    // Verify event data contains JSON
                    assertThat(failure.getEventData()).isNotNull();
                    assertThat(failure.getEventData()).contains(event.getUserId());
                    assertThat(failure.getEventData()).contains(event.getEmail());

                    // Verify error details
                    assertThat(failure.getErrorMessage()).contains("NPE in handler");
                    assertThat(failure.getStackTrace()).contains("NullPointerException");
                    assertThat(failure.getStackTrace()).contains("ProjectionFailureIntegrationTest");

                    // Verify timestamps
                    assertThat(failure.getFailedAt()).isNotNull();
                });
    }

    private UserRegisteredEvent createTestEvent() {
        String userId = "user-" + UUID.randomUUID();
        EventContext.setCorrelationId("test-" + UUID.randomUUID());
        UserRegisteredEvent event = new UserRegisteredEvent(
                userId,
                "John",
                "Doe",
                "john.doe@example.com",
                UserStatus.NOT_VERIFIED,
                LocalDateTime.now(),
                List.of(UserRole.USER)
        );

        // Save event to event store so it has a global sequence
        eventStore.saveEvents(userId, List.of(event), -1);

        return event;
    }

    /**
     * Abstract test handler for testing purposes.
     */
    private static abstract class TestEventHandler implements EventHandler<UserRegisteredEvent> {
        // Subclasses implement handle()
    }
}
