package com.hsamid.bikerental.bike.integration;

import com.hsamid.bikerental.bike.command.api.BikeCommandController;
import com.hsamid.bikerental.bike.command.domain.events.*;
import com.hsamid.bikerental.bike.query.readmodel.BikeReadModel;
import com.hsamid.bikerental.bike.query.repository.BikeReadRepository;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.domain.EventStore;
import com.hsamid.bikerental.common.valueobjects.bike.BikeStatus;
import com.hsamid.bikerental.common.valueobjects.bike.BikeType;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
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
 * Integration test for BikeCommandController.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@Testcontainers
@DisplayName("Bike Command Controller Integration Tests")
class BikeCommandControllerIntegrationTest {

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
    private BikeReadRepository bikeReadRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final String MEDIA_TYPE_V1 = BikeCommandController.MEDIA_TYPE_V1;

    @BeforeEach
    void setUp() {
        // Clean up before each test - both event store (PostgreSQL) and read model (MongoDB)
        jdbcTemplate.execute("DELETE FROM event_store");
        bikeReadRepository.deleteAll();
    }

    @Test
    @DisplayName("Register bike creates event and updates read model")
    void registerBikeSuccessfully() {
        // Given: Valid bike registration request
        String requestBody = """
            {
              "bikeType": "MOUNTAIN",
              "latitude": 52.3676,
              "longitude": 4.9041
            }
            """;

        String correlationId = UUID.randomUUID().toString();

        // When: POST /api/bikes
        BikeCommandController.BikeResponse response = webTestClient.post()
                .uri("/api/bikes")
                .header("X-Correlation-ID", correlationId)
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().exists("Location")
                .expectBody(BikeCommandController.BikeResponse.class)
                .returnResult()
                .getResponseBody();

        // Then: Response should contain bike ID
        assertThat(response).isNotNull();
        assertThat(response.bikeId()).isNotNull();
        assertThat(response.message()).isEqualTo("Bike registered successfully");

        String bikeId = response.bikeId();

        // Then: Event should be stored in event store
        List<DomainEvent> events = eventStore.getEventsForAggregate(bikeId);
        assertThat(events).hasSize(1);
        assertThat(events.getFirst()).isInstanceOf(BikeRegisteredEvent.class);

        BikeRegisteredEvent event = (BikeRegisteredEvent) events.getFirst();
        assertThat(event.getBikeId()).isEqualTo(bikeId);
        assertThat(event.getBikeType()).isEqualTo(BikeType.MOUNTAIN);
        assertThat(event.getLocation().latitude()).isEqualTo(52.3676);
        assertThat(event.getLocation().longitude()).isEqualTo(4.9041);

        // Then: Read model should be updated via projection (eventually consistent)
        await()
                .atMost(Duration.ofSeconds(5))
                .pollInterval(Duration.ofMillis(100))
                .untilAsserted(() -> {
                    BikeReadModel readModel = bikeReadRepository.findById(bikeId).orElse(null);
                    assertThat(readModel).isNotNull();
                    assertThat(readModel.getBikeType()).isEqualTo(BikeType.MOUNTAIN);
                    assertThat(readModel.getLatitude()).isEqualTo(52.3676);
                    assertThat(readModel.getLongitude()).isEqualTo(4.9041);
                    assertThat(readModel.getStatus()).isEqualTo(BikeStatus.AVAILABLE);
                    assertThat(readModel.getTotalRentals()).isZero();
                });
    }

    @Test
    @DisplayName("Register multiple bikes with different types")
    void registerMultipleBikes() {
        // Register MOUNTAIN bike
        String mountainBikeRequest = """
            {
              "bikeType": "MOUNTAIN",
              "latitude": 40.7128,
              "longitude": -74.0060
            }
            """;

        BikeCommandController.BikeResponse mountainBike = webTestClient.post()
                .uri("/api/bikes")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(mountainBikeRequest)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(BikeCommandController.BikeResponse.class)
                .returnResult()
                .getResponseBody();

        // Register CITY bike
        String cityBikeRequest = """
            {
              "bikeType": "CITY",
              "latitude": 51.5074,
              "longitude": -0.1278
            }
            """;

        BikeCommandController.BikeResponse cityBike = webTestClient.post()
                .uri("/api/bikes")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(cityBikeRequest)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(BikeCommandController.BikeResponse.class)
                .returnResult()
                .getResponseBody();

        // Register ELECTRIC bike
        String electricBikeRequest = """
            {
              "bikeType": "ELECTRIC",
              "latitude": 48.8566,
              "longitude": 2.3522
            }
            """;

        BikeCommandController.BikeResponse electricBike = webTestClient.post()
                .uri("/api/bikes")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(electricBikeRequest)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(BikeCommandController.BikeResponse.class)
                .returnResult()
                .getResponseBody();

        // Then: All bikes should be registered with different IDs
        assertThat(mountainBike).isNotNull();
        assertThat(cityBike).isNotNull();
        assertThat(electricBike).isNotNull();

        assertThat(mountainBike.bikeId()).isNotEqualTo(cityBike.bikeId());
        assertThat(mountainBike.bikeId()).isNotEqualTo(electricBike.bikeId());
        assertThat(cityBike.bikeId()).isNotEqualTo(electricBike.bikeId());

        // Then: All bikes should be in read model
        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    List<BikeReadModel> allBikes = bikeReadRepository.findAll();
                    assertThat(allBikes).hasSize(3);

                    List<BikeReadModel> availableBikes = bikeReadRepository.findByStatus(BikeStatus.AVAILABLE);
                    assertThat(availableBikes).hasSize(3);
                });
    }

    @Test
    @DisplayName("Register bike with idempotency key returns same bike ID")
    void registerBikeWithIdempotency() {
        String idempotencyKey = UUID.randomUUID().toString();

        String requestBody = """
            {
              "bikeType": "CITY",
              "latitude": 35.6762,
              "longitude": 139.6503
            }
            """;

        // First request - check response for debugging
        var result = webTestClient.post()
                .uri("/api/bikes")
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody)
                .exchange()
                .expectBody(String.class)
                .returnResult();

        System.out.println("Response Status: " + result.getStatus());
        System.out.println("Response Body: " + result.getResponseBody());

        BikeCommandController.BikeResponse response1 = webTestClient.post()
                .uri("/api/bikes")
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(BikeCommandController.BikeResponse.class)
                .returnResult()
                .getResponseBody();

        assertThat(response1).isNotNull();
        String bikeId1 = response1.bikeId();

        BikeCommandController.BikeResponse response2 = webTestClient.post()
                .uri("/api/bikes")
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(BikeCommandController.BikeResponse.class)
                .returnResult()
                .getResponseBody();

        assertThat(response2).isNotNull();
        String bikeId2 = response2.bikeId();

        assertThat(bikeId1).isEqualTo(bikeId2);

        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    List<BikeReadModel> allBikes = bikeReadRepository.findAll();
                    assertThat(allBikes).hasSize(1);
                    assertThat(allBikes.getFirst().getBikeId()).isEqualTo(bikeId1);
                });

        List<DomainEvent> events = eventStore.getEventsForAggregate(bikeId1);
        assertThat(events).hasSize(1);
    }

    @Test
    @DisplayName("Register bike with invalid latitude returns 422")
    void registerBikeWithInvalidLatitude() {
        // Latitude > 90 (invalid)
        String requestBody = """
            {
              "bikeType": "MOUNTAIN",
              "latitude": 100.0,
              "longitude": 4.9041
            }
            """;

        webTestClient.post()
                .uri("/api/bikes")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY)
                .expectBody()
                .jsonPath("$.title").exists()
                .jsonPath("$.detail").exists();

        String requestBody2 = """
            {
              "bikeType": "MOUNTAIN",
              "latitude": -100.0,
              "longitude": 4.9041
            }
            """;

        webTestClient.post()
                .uri("/api/bikes")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody2)
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
    }

    @Test
    @DisplayName("Register bike with invalid longitude returns 400")
    void registerBikeWithInvalidLongitude() {
        String requestBody = """
            {
              "bikeType": "MOUNTAIN",
              "latitude": 52.3676,
              "longitude": 200.0
            }
            """;

        webTestClient.post()
                .uri("/api/bikes")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);

        String requestBody2 = """
            {
              "bikeType": "MOUNTAIN",
              "latitude": 52.3676,
              "longitude": -200.0
            }
            """;

        webTestClient.post()
                .uri("/api/bikes")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody2)
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
    }

    @Test
    @DisplayName("Register bike with null bike type returns 422")
    void registerBikeWithNullBikeType() {
        String requestBody = """
            {
              "bikeType": null,
              "latitude": 52.3676,
              "longitude": 4.9041
            }
            """;

        webTestClient.post()
                .uri("/api/bikes")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("Register bike with invalid idempotency key format returns 400")
    void registerBikeWithInvalidIdempotencyKey() {
        String requestBody = """
            {
              "bikeType": "MOUNTAIN",
              "latitude": 52.3676,
              "longitude": 4.9041
            }
            """;

        webTestClient.post()
                .uri("/api/bikes")
                .header("Idempotency-Key", "not-a-valid-uuid")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Invalid Idempotency Key");
    }

    @Test
    @DisplayName("Register bike without idempotency key works correctly")
    void registerBikeWithoutIdempotencyKey() {
        String requestBody = """
            {
              "bikeType": "KIDS",
              "latitude": -33.8688,
              "longitude": 151.2093
            }
            """;

        BikeCommandController.BikeResponse response = webTestClient.post()
                .uri("/api/bikes")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(BikeCommandController.BikeResponse.class)
                .returnResult()
                .getResponseBody();

        assertThat(response).isNotNull();
        assertThat(response.bikeId()).isNotNull();

        // Verify read model
        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    BikeReadModel readModel = bikeReadRepository.findById(response.bikeId()).orElse(null);
                    assertThat(readModel).isNotNull();
                    assertThat(readModel.getBikeType()).isEqualTo(BikeType.KIDS);
                });
    }

    @Test
    @DisplayName("Register bike with correlation ID includes it in logs")
    void registerBikeWithCorrelationId() {
        String correlationId = "test-correlation-" + UUID.randomUUID();

        String requestBody = """
            {
              "bikeType": "ELECTRIC",
              "latitude": 37.7749,
              "longitude": -122.4194
            }
            """;

        BikeCommandController.BikeResponse response = webTestClient.post()
                .uri("/api/bikes")
                .header("X-Correlation-ID", correlationId)
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(BikeCommandController.BikeResponse.class)
                .returnResult()
                .getResponseBody();

        assertThat(response).isNotNull();

        // Verify event contains correlation ID
        List<DomainEvent> events = eventStore.getEventsForAggregate(response.bikeId());
        assertThat(events).hasSize(1);

        BikeRegisteredEvent event = (BikeRegisteredEvent) events.getFirst();
        assertThat(event.getCorrelationId()).isEqualTo(correlationId);
    }

    @Test
    @DisplayName("Register bikes at boundary coordinates")
    void registerBikesAtBoundaryCoordinates() {
        // Test boundary values for latitude and longitude
        String[][] boundaryRequests = {
                {"MOUNTAIN", "90.0", "180.0"},      // Max lat, max lon
                {"CITY", "-90.0", "-180.0"},         // Min lat, min lon
                {"ELECTRIC", "0.0", "0.0"},          // Equator, Prime Meridian
                {"KIDS", "90.0", "-180.0"},          // Max lat, min lon
                {"MOUNTAIN", "-90.0", "180.0"}       // Min lat, max lon
        };

        for (String[] boundary : boundaryRequests) {
            String requestBody = String.format("""
                {
                  "bikeType": "%s",
                  "latitude": %s,
                  "longitude": %s
                }
                """, boundary[0], boundary[1], boundary[2]);

            BikeCommandController.BikeResponse response = webTestClient.post()
                    .uri("/api/bikes")
                    .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                    .bodyValue(requestBody)
                    .exchange()
                    .expectStatus().isCreated()
                    .expectBody(BikeCommandController.BikeResponse.class)
                    .returnResult()
                    .getResponseBody();

            assertThat(response).isNotNull();
            assertThat(response.bikeId()).isNotNull();
        }

        // Verify all bikes are in read model
        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    List<BikeReadModel> allBikes = bikeReadRepository.findAll();
                    assertThat(allBikes).hasSize(5);
                });
    }

    @Test
    @DisplayName("Update bike location updates coordinates in read model")
    void updateBikeLocation() {
        // Given: Register a bike first
        String registerRequest = """
            {
              "bikeType": "CITY",
              "latitude": 52.3676,
              "longitude": 4.9041
            }
            """;

        BikeCommandController.BikeResponse registerResponse = webTestClient.post()
                .uri("/api/bikes")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(registerRequest)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(BikeCommandController.BikeResponse.class)
                .returnResult()
                .getResponseBody();

        String bikeId = registerResponse.bikeId();

        // Wait for initial projection
        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    BikeReadModel readModel = bikeReadRepository.findById(bikeId).orElse(null);
                    assertThat(readModel).isNotNull();
                });

        // When: Update bike location
        String correlationId = UUID.randomUUID().toString();
        double newLat = 48.8566;
        double newLon = 2.3522;

        BikeCommandController.BikeResponse updateResponse = webTestClient.put()
                .uri("/api/bikes/{id}/update-location?lat={lat}&lon={lon}", bikeId, newLat, newLon)
                .header("X-Correlation-ID", correlationId)
                .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .exchange()
                .expectStatus().isOk()
                .expectBody(BikeCommandController.BikeResponse.class)
                .returnResult()
                .getResponseBody();

        // Then: Response should confirm update
        assertThat(updateResponse).isNotNull();
        assertThat(updateResponse.bikeId()).isEqualTo(bikeId);
        assertThat(updateResponse.message()).contains("location updated");

        // Then: Read model should be updated with new coordinates
        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    BikeReadModel readModel = bikeReadRepository.findById(bikeId).orElse(null);
                    assertThat(readModel).isNotNull();
                    assertThat(readModel.getLatitude()).isEqualTo(newLat);
                    assertThat(readModel.getLongitude()).isEqualTo(newLon);
                    assertThat(readModel.getStatus()).isEqualTo(BikeStatus.AVAILABLE);
                });

        // Then: Event store should contain both events
        List<DomainEvent> events = eventStore.getEventsForAggregate(bikeId);
        assertThat(events).hasSize(2); // BikeRegisteredEvent + BikeLocationUpdatedEvent
    }

    @Test
    @DisplayName("Update location for non-existent bike returns 404")
    void updateLocationForNonExistentBike() {
        String nonExistentBikeId = UUID.randomUUID().toString();

        webTestClient.put()
                .uri("/api/bikes/{id}/update-location?lat={lat}&lon={lon}", nonExistentBikeId, 52.0, 4.0)
                .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .exchange()
                .expectStatus().isNotFound();
    }

    @DisplayName("Bike maintenance tests")
    @Nested
    class BikeMaintenanceTests {

        @Test
        @DisplayName("Mark bike for maintenance changes status to IN_MAINTENANCE")
        void markBikeForMaintenance() {
            // Given: Register a bike first
            String registerRequest = """
                {
                  "bikeType": "MOUNTAIN",
                  "latitude": 40.7128,
                  "longitude": -74.0060
                }
                """;

            BikeCommandController.BikeResponse registerResponse = webTestClient.post()
                    .uri("/api/bikes")
                    .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                    .bodyValue(registerRequest)
                    .exchange()
                    .expectStatus().isCreated()
                    .expectBody(BikeCommandController.BikeResponse.class)
                    .returnResult()
                    .getResponseBody();

            String bikeId = registerResponse.bikeId();

            // Wait for bike to be available
            await()
                    .atMost(Duration.ofSeconds(5))
                    .untilAsserted(() -> {
                        BikeReadModel readModel = bikeReadRepository.findById(bikeId).orElse(null);
                        assertThat(readModel).isNotNull();
                        assertThat(readModel.getStatus()).isEqualTo(BikeStatus.AVAILABLE);
                    });

            // When: Mark bike for maintenance
            String correlationId = UUID.randomUUID().toString();

            BikeCommandController.BikeResponse maintenanceResponse = webTestClient.put()
                    .uri("/api/bikes/{id}/maintenance", bikeId)
                    .header("X-Correlation-ID", correlationId)
                    .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody(BikeCommandController.BikeResponse.class)
                    .returnResult()
                    .getResponseBody();

            // Then: Response should confirm maintenance
            assertThat(maintenanceResponse).isNotNull();
            assertThat(maintenanceResponse.bikeId()).isEqualTo(bikeId);
            assertThat(maintenanceResponse.message()).contains("maintenance");

            // Then: Read model should show status as IN_MAINTENANCE
            await()
                    .atMost(Duration.ofSeconds(5))
                    .untilAsserted(() -> {
                        BikeReadModel readModel = bikeReadRepository.findById(bikeId).orElse(null);
                        assertThat(readModel).isNotNull();
                        assertThat(readModel.getStatus()).isEqualTo(BikeStatus.MAINTENANCE);
                    });
        }

        @Test
        @DisplayName("Complete maintenance changes status back to AVAILABLE")
        void completeMaintenance() {
            // Given: Register and mark bike for maintenance
            String registerRequest = """
                {
                  "bikeType": "ELECTRIC",
                  "latitude": 51.5074,
                  "longitude": -0.1278
                }
                """;

            BikeCommandController.BikeResponse registerResponse = webTestClient.post()
                    .uri("/api/bikes")
                    .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                    .bodyValue(registerRequest)
                    .exchange()
                    .expectStatus().isCreated()
                    .expectBody(BikeCommandController.BikeResponse.class)
                    .returnResult()
                    .getResponseBody();

            String bikeId = registerResponse.bikeId();

            // Mark for maintenance
            webTestClient.put()
                    .uri("/api/bikes/{id}/maintenance", bikeId)
                    .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                    .exchange()
                    .expectStatus().isOk();

            // Wait for maintenance status
            await()
                    .atMost(Duration.ofSeconds(5))
                    .untilAsserted(() -> {
                        BikeReadModel readModel = bikeReadRepository.findById(bikeId).orElse(null);
                        assertThat(readModel).isNotNull();
                        assertThat(readModel.getStatus()).isEqualTo(BikeStatus.MAINTENANCE);
                    });

            // When: Complete maintenance
            String correlationId = UUID.randomUUID().toString();

            BikeCommandController.BikeResponse completeResponse = webTestClient.put()
                    .uri("/api/bikes/{id}/complete-maintenance", bikeId)
                    .header("X-Correlation-ID", correlationId)
                    .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody(BikeCommandController.BikeResponse.class)
                    .returnResult()
                    .getResponseBody();

            // Then: Response should confirm completion
            assertThat(completeResponse).isNotNull();
            assertThat(completeResponse.bikeId()).isEqualTo(bikeId);
            assertThat(completeResponse.message()).contains("completed");

            // Then: Read model should show status as AVAILABLE again
            await()
                    .atMost(Duration.ofSeconds(5))
                    .untilAsserted(() -> {
                        BikeReadModel readModel = bikeReadRepository.findById(bikeId).orElse(null);
                        assertThat(readModel).isNotNull();
                        assertThat(readModel.getStatus()).isEqualTo(BikeStatus.AVAILABLE);
                    });

            // Verify event store has all events
            List<DomainEvent> events = eventStore.getEventsForAggregate(bikeId);
            assertThat(events).hasSize(3); // Registered + MarkedForMaintenance + MaintenanceCompleted
        }

        @Test
        @DisplayName("Mark non-existent bike for maintenance returns 404")
        void markNonExistentBikeForMaintenance() {
            String nonExistentBikeId = UUID.randomUUID().toString();

            webTestClient.put()
                    .uri("/api/bikes/{id}/maintenance", nonExistentBikeId)
                    .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                    .exchange()
                    .expectStatus().isNotFound();
        }

        @Test
        @DisplayName("Complete maintenance on non-existent bike returns 404")
        void completeMaintenanceOnNonExistentBike() {
            String nonExistentBikeId = UUID.randomUUID().toString();

            webTestClient.put()
                    .uri("/api/bikes/{id}/complete-maintenance", nonExistentBikeId)
                    .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                    .exchange()
                    .expectStatus().isNotFound();
        }
    }

    @Test
    @DisplayName("Retire bike changes status to RETIRED")
    void retireBike() {
        // Given: Register a bike first
        String registerRequest = """
            {
              "bikeType": "KIDS",
              "latitude": 35.6762,
              "longitude": 139.6503
            }
            """;

        BikeCommandController.BikeResponse registerResponse = webTestClient.post()
                .uri("/api/bikes")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(registerRequest)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(BikeCommandController.BikeResponse.class)
                .returnResult()
                .getResponseBody();

        String bikeId = registerResponse.bikeId();

        // Wait for bike to be available
        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    BikeReadModel readModel = bikeReadRepository.findById(bikeId).orElse(null);
                    assertThat(readModel).isNotNull();
                    assertThat(readModel.getStatus()).isEqualTo(BikeStatus.AVAILABLE);
                });

        // When: Retire bike
        String correlationId = UUID.randomUUID().toString();

        BikeCommandController.BikeResponse retireResponse = webTestClient.delete()
                .uri("/api/bikes/{id}/retire", bikeId)
                .header("X-Correlation-ID", correlationId)
                .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .exchange()
                .expectStatus().isOk()
                .expectBody(BikeCommandController.BikeResponse.class)
                .returnResult()
                .getResponseBody();

        // Then: Response should confirm retirement
        assertThat(retireResponse).isNotNull();
        assertThat(retireResponse.bikeId()).isEqualTo(bikeId);
        assertThat(retireResponse.message()).contains("retired");

        // Then: Read model should show status as RETIRED
        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    BikeReadModel readModel = bikeReadRepository.findById(bikeId).orElse(null);
                    assertThat(readModel).isNotNull();
                    assertThat(readModel.getStatus()).isEqualTo(BikeStatus.RETIRED);
                });

        // Verify event store has both events
        List<DomainEvent> events = eventStore.getEventsForAggregate(bikeId);
        assertThat(events).hasSize(2); // BikeRegisteredEvent + BikeRetiredEvent
    }

    @Test
    @DisplayName("Retire non-existent bike returns 404")
    void retireNonExistentBike() {
        String nonExistentBikeId = UUID.randomUUID().toString();

        webTestClient.delete()
                .uri("/api/bikes/{id}/retire", nonExistentBikeId)
                .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    @DisplayName("Full bike lifecycle: register → update location → maintenance → complete → retire")
    void fullBikeLifecycle() {
        // 1. Register bike
        String registerRequest = """
            {
              "bikeType": "MOUNTAIN",
              "latitude": 45.4215,
              "longitude": -75.6972
            }
            """;

        BikeCommandController.BikeResponse bike = webTestClient.post()
                .uri("/api/bikes")
                .contentType(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .bodyValue(registerRequest)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(BikeCommandController.BikeResponse.class)
                .returnResult()
                .getResponseBody();

        Assertions.assertNotNull(bike);

        String bikeId = bike.bikeId();

        // 2. Update location
        webTestClient.put()
                .uri("/api/bikes/{id}/update-location?lat={lat}&lon={lon}", bikeId, 45.5017, -73.5673)
                .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .exchange()
                .expectStatus().isOk();

        // 3. Mark for maintenance
        webTestClient.put()
                .uri("/api/bikes/{id}/maintenance", bikeId)
                .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .exchange()
                .expectStatus().isOk();

        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    BikeReadModel readModel = bikeReadRepository.findById(bikeId).orElse(null);
                    assertThat(readModel).isNotNull();
                    assertThat(readModel.getStatus()).isEqualTo(BikeStatus.MAINTENANCE);
                });

        // 4. Complete maintenance
        webTestClient.put()
                .uri("/api/bikes/{id}/complete-maintenance", bikeId)
                .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .exchange()
                .expectStatus().isOk();

        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    BikeReadModel readModel = bikeReadRepository.findById(bikeId).orElse(null);
                    assertThat(readModel).isNotNull();
                    assertThat(readModel.getStatus()).isEqualTo(BikeStatus.AVAILABLE);
                });

        // 5. Retire bike
        webTestClient.delete()
                .uri("/api/bikes/{id}/retire", bikeId)
                .accept(MediaType.parseMediaType(MEDIA_TYPE_V1))
                .exchange()
                .expectStatus().isOk();

        // Verify final state
        await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    BikeReadModel readModel = bikeReadRepository.findById(bikeId).orElse(null);
                    assertThat(readModel).isNotNull();
                    assertThat(readModel.getStatus()).isEqualTo(BikeStatus.RETIRED);
                    assertThat(readModel.getLatitude()).isEqualTo(45.5017);
                    assertThat(readModel.getLongitude()).isEqualTo(-73.5673);
                });

        // Verify all events in event store
        List<DomainEvent> events = eventStore.getEventsForAggregate(bikeId);
        assertThat(events).hasSize(5);
        org.assertj.core.api.Assertions.assertThat(events.stream().map(DomainEvent::getEventType))
                .containsExactly(
                        BikeRegisteredEvent.class.getSimpleName(),
                        BikeLocationUpdatedEvent.class.getSimpleName(),
                        BikeMarkedForMaintenanceEvent.class.getSimpleName(),
                        BikeMaintenanceCompletedEvent.class.getSimpleName(),
                        BikeRetiredEvent.class.getSimpleName()
                );
    }
}
