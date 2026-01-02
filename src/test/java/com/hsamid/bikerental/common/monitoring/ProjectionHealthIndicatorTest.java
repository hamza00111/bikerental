package com.hsamid.bikerental.common.monitoring;

import com.hsamid.bikerental.common.domain.EventStore;
import com.hsamid.bikerental.common.messaging.dlq.DLQStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.Status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/**
 * Unit tests for ProjectionHealthIndicator with DLQHealthProvider abstraction.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ProjectionHealthIndicator")
class ProjectionHealthIndicatorTest {

    @Mock
    private DLQHealthProvider bikeProvider;

    @Mock
    private DLQHealthProvider userProvider;

    @Mock
    private EventStore<String> eventStore;

    private ProjectionHealthIndicator healthIndicator;

    @BeforeEach
    void setUp() {
        lenient().when(bikeProvider.getContextName()).thenReturn("bike");
        lenient().when(userProvider.getContextName()).thenReturn("user");

        healthIndicator = new ProjectionHealthIndicator(
            List.of(bikeProvider, userProvider),
            eventStore
        );
    }

    @Test
    @DisplayName("Should report UP when DLQ is empty")
    void healthyWhenDlqEmpty() {
        // Given
        when(bikeProvider.countByStatus(any())).thenReturn(0L);
        when(userProvider.countByStatus(any())).thenReturn(0L);
        when(bikeProvider.getOldestFailureTime(any())).thenReturn(Optional.empty());
        when(userProvider.getOldestFailureTime(any())).thenReturn(Optional.empty());
        when(bikeProvider.getOldestPendingSequence()).thenReturn(Optional.empty());
        when(userProvider.getOldestPendingSequence()).thenReturn(Optional.empty());

        // When
        Health health = healthIndicator.health();

        // Then
        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails().get("total_dlq_size")).isEqualTo(0L);
    }

    @Test
    @DisplayName("Should report DEGRADED when DLQ size exceeds warning threshold")
    void degradedWhenDlqSizeWarning() {
        // Given - 60 pending failures (warning threshold is 50)
        when(bikeProvider.countByStatus(DLQStatus.PENDING)).thenReturn(30L);
        when(bikeProvider.countByStatus(DLQStatus.RETRYING)).thenReturn(0L);
        when(bikeProvider.countByStatus(DLQStatus.RESOLVED)).thenReturn(0L);
        when(bikeProvider.countByStatus(DLQStatus.ABANDONED)).thenReturn(0L);
        when(userProvider.countByStatus(DLQStatus.PENDING)).thenReturn(30L);
        when(userProvider.countByStatus(DLQStatus.RETRYING)).thenReturn(0L);
        when(userProvider.countByStatus(DLQStatus.RESOLVED)).thenReturn(0L);
        when(userProvider.countByStatus(DLQStatus.ABANDONED)).thenReturn(0L);
        when(bikeProvider.getOldestFailureTime(any())).thenReturn(Optional.empty());
        when(userProvider.getOldestFailureTime(any())).thenReturn(Optional.empty());
        when(bikeProvider.getOldestPendingSequence()).thenReturn(Optional.empty());
        when(userProvider.getOldestPendingSequence()).thenReturn(Optional.empty());

        // When
        Health health = healthIndicator.health();

        // Then
        assertThat(health.getStatus().getCode()).isEqualTo("DEGRADED");
        assertThat(health.getDetails().get("total_dlq_size")).isEqualTo(60L);
        assertThat(health.getDetails().get("total_pending")).isEqualTo(60L);
    }

    @Test
    @DisplayName("Should report DOWN when DLQ size exceeds critical threshold")
    void downWhenDlqSizeCritical() {
        // Given - 150 pending failures (critical threshold is 100)
        when(bikeProvider.countByStatus(DLQStatus.PENDING)).thenReturn(80L);
        when(bikeProvider.countByStatus(DLQStatus.RETRYING)).thenReturn(0L);
        when(bikeProvider.countByStatus(DLQStatus.RESOLVED)).thenReturn(0L);
        when(bikeProvider.countByStatus(DLQStatus.ABANDONED)).thenReturn(0L);
        when(userProvider.countByStatus(DLQStatus.PENDING)).thenReturn(70L);
        when(userProvider.countByStatus(DLQStatus.RETRYING)).thenReturn(0L);
        when(userProvider.countByStatus(DLQStatus.RESOLVED)).thenReturn(0L);
        when(userProvider.countByStatus(DLQStatus.ABANDONED)).thenReturn(0L);
        when(bikeProvider.getOldestFailureTime(any())).thenReturn(Optional.empty());
        when(userProvider.getOldestFailureTime(any())).thenReturn(Optional.empty());
        when(bikeProvider.getOldestPendingSequence()).thenReturn(Optional.empty());
        when(userProvider.getOldestPendingSequence()).thenReturn(Optional.empty());

        // When
        Health health = healthIndicator.health();

        // Then
        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails().get("total_dlq_size")).isEqualTo(150L);
    }

    @Test
    @DisplayName("Should report DEGRADED when oldest failure age exceeds warning threshold")
    void degradedWhenOldFailureWarning() {
        // Given - Oldest failure is 35 minutes old (warning threshold is 30 minutes)
        LocalDateTime failedAt = LocalDateTime.now().minusMinutes(35);

        when(bikeProvider.countByStatus(any())).thenReturn(3L);
        when(userProvider.countByStatus(any())).thenReturn(2L);
        when(bikeProvider.getOldestFailureTime(DLQStatus.PENDING))
                .thenReturn(Optional.of(failedAt));
        when(bikeProvider.getOldestFailureTime(DLQStatus.RETRYING))
                .thenReturn(Optional.empty());
        when(userProvider.getOldestFailureTime(any())).thenReturn(Optional.empty());
        when(bikeProvider.getOldestPendingSequence()).thenReturn(Optional.empty());
        when(userProvider.getOldestPendingSequence()).thenReturn(Optional.empty());

        // When
        Health health = healthIndicator.health();

        // Then
        assertThat(health.getStatus().getCode()).isEqualTo("DEGRADED");
        assertThat(health.getDetails().get("oldest_failure_age_minutes")).isNotNull();
        Long age = (Long) health.getDetails().get("oldest_failure_age_minutes");
        assertThat(age).isGreaterThanOrEqualTo(35L);
    }

    @Test
    @DisplayName("Should report DOWN when oldest failure age exceeds critical threshold")
    void downWhenOldFailureCritical() {
        // Given - Oldest failure is 65 minutes old (critical threshold is 60 minutes)
        LocalDateTime failedAt = LocalDateTime.now().minusMinutes(65);

        when(bikeProvider.countByStatus(any())).thenReturn(3L);
        when(userProvider.countByStatus(any())).thenReturn(2L);
        when(userProvider.getOldestFailureTime(DLQStatus.PENDING))
                .thenReturn(Optional.of(failedAt));
        when(userProvider.getOldestFailureTime(DLQStatus.RETRYING))
                .thenReturn(Optional.empty());
        when(bikeProvider.getOldestFailureTime(any())).thenReturn(Optional.empty());
        when(bikeProvider.getOldestPendingSequence()).thenReturn(Optional.empty());
        when(userProvider.getOldestPendingSequence()).thenReturn(Optional.empty());

        // When
        Health health = healthIndicator.health();

        // Then
        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
    }

    @Test
    @DisplayName("Should calculate and report sequence lag")
    void calculateSequenceLag() {
        // Given
        when(bikeProvider.countByStatus(any())).thenReturn(1L);
        when(userProvider.countByStatus(any())).thenReturn(0L);
        when(bikeProvider.getOldestFailureTime(any())).thenReturn(Optional.empty());
        when(userProvider.getOldestFailureTime(any())).thenReturn(Optional.empty());
        when(bikeProvider.getOldestPendingSequence())
                .thenReturn(Optional.of(10000L));
        when(userProvider.getOldestPendingSequence())
                .thenReturn(Optional.empty());
        when(eventStore.getLatestGlobalSequence()).thenReturn(12000L);

        // When
        Health health = healthIndicator.health();

        // Then
        assertThat(health.getDetails().get("oldest_failure_sequence")).isEqualTo(10000L);
        assertThat(health.getDetails().get("latest_event_sequence")).isEqualTo(12000L);
        assertThat(health.getDetails().get("sequence_lag")).isEqualTo(2000L);
    }

    @Test
    @DisplayName("Should report DOWN when sequence lag exceeds critical threshold")
    void downWhenSequenceLagCritical() {
        // Given - Lag of 6000 (critical threshold is 5000)
        when(bikeProvider.countByStatus(any())).thenReturn(0L);
        when(userProvider.countByStatus(any())).thenReturn(1L);
        when(bikeProvider.getOldestFailureTime(any())).thenReturn(Optional.empty());
        when(userProvider.getOldestFailureTime(any())).thenReturn(Optional.empty());
        when(bikeProvider.getOldestPendingSequence()).thenReturn(Optional.empty());
        when(userProvider.getOldestPendingSequence())
                .thenReturn(Optional.of(5000L));
        when(eventStore.getLatestGlobalSequence()).thenReturn(11000L);

        // When
        Health health = healthIndicator.health();

        // Then
        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails().get("sequence_lag")).isEqualTo(6000L);
    }

    @Test
    @DisplayName("Should include all status counts in details")
    void includeAllStatusCounts() {
        // Given
        when(bikeProvider.countByStatus(DLQStatus.PENDING)).thenReturn(6L);
        when(bikeProvider.countByStatus(DLQStatus.RETRYING)).thenReturn(3L);
        when(bikeProvider.countByStatus(DLQStatus.RESOLVED)).thenReturn(50L);
        when(bikeProvider.countByStatus(DLQStatus.ABANDONED)).thenReturn(10L);
        when(userProvider.countByStatus(DLQStatus.PENDING)).thenReturn(4L);
        when(userProvider.countByStatus(DLQStatus.RETRYING)).thenReturn(2L);
        when(userProvider.countByStatus(DLQStatus.RESOLVED)).thenReturn(50L);
        when(userProvider.countByStatus(DLQStatus.ABANDONED)).thenReturn(10L);
        when(bikeProvider.getOldestFailureTime(any())).thenReturn(Optional.empty());
        when(userProvider.getOldestFailureTime(any())).thenReturn(Optional.empty());
        when(bikeProvider.getOldestPendingSequence()).thenReturn(Optional.empty());
        when(userProvider.getOldestPendingSequence()).thenReturn(Optional.empty());

        // When
        Health health = healthIndicator.health();

        // Then
        assertThat(health.getDetails().get("total_pending")).isEqualTo(10L);
        assertThat(health.getDetails().get("total_retrying")).isEqualTo(5L);
        assertThat(health.getDetails().get("total_resolved")).isEqualTo(100L);
        assertThat(health.getDetails().get("total_abandoned")).isEqualTo(20L);
        assertThat(health.getDetails().get("total_dlq_size")).isEqualTo(15L); // pending + retrying
    }

    @Test
    @DisplayName("Should report DOWN when provider throws exception")
    void downWhenProviderFails() {
        // Given
        when(bikeProvider.countByStatus(any())).thenThrow(new RuntimeException("DB error"));

        // When
        Health health = healthIndicator.health();

        // Then
        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
    }
}
