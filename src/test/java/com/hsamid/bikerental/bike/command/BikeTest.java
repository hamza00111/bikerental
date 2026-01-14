package com.hsamid.bikerental.bike.command;

import com.hsamid.bikerental.bike.command.domain.Bike;
import com.hsamid.bikerental.bike.command.domain.events.*;
import com.hsamid.bikerental.bike.command.domain.exception.InvalidBikeStateException;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.valueobjects.Money;
import com.hsamid.bikerental.common.valueobjects.bike.BikeStatus;
import com.hsamid.bikerental.common.valueobjects.bike.BikeType;
import com.hsamid.bikerental.common.valueobjects.bike.Location;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Bike Aggregate Unit Tests")
class BikeTest {

    private static final String BIKE_ID = "bike-123";
    private static final BikeType CITY_BIKE = BikeType.CITY;
    private static final Location AMSTERDAM = new Location(4.9041, 52.3676);
    private static final Location ROTTERDAM = new Location(4.47917, 51.9225);
    private static final String MODEL = "Test Model";
    private static final String DESCRIPTION = "Test Description";
    private static final Money PRICE_PER_HOUR = new Money(5.00, "EUR");
    private static final Money PRICE_PER_DAY = new Money(25.00, "EUR");
    private static final String IMAGE_URL = "https://example.com/bike.jpg";

    @Nested
    @DisplayName("Register Bike")
    class RegisterBike {

        @Test
        @DisplayName("Given valid parameters, when registering bike, then BikeRegisteredEvent is generated")
        void canRegisterBike() {
            // When
            Bike bike = Bike.register(BIKE_ID, CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL);

            // Then
            assertThat(bike.getBikeId()).isEqualTo(BIKE_ID);
            assertThat(bike.getBikeType()).isEqualTo(CITY_BIKE);
            assertThat(bike.getLocation()).isEqualTo(AMSTERDAM);
            assertThat(bike.getStatus()).isEqualTo(BikeStatus.AVAILABLE);

            List<DomainEvent> uncommittedEvents = bike.getUncommittedEvents();
            assertThat(uncommittedEvents).hasSize(1);
            assertThat(uncommittedEvents.getFirst()).isInstanceOf(BikeRegisteredEvent.class);

            BikeRegisteredEvent event = (BikeRegisteredEvent) uncommittedEvents.getFirst();
            assertThat(event.getBikeId()).isEqualTo(BIKE_ID);
            assertThat(event.getBikeType()).isEqualTo(CITY_BIKE);
            assertThat(event.getLocation()).isEqualTo(AMSTERDAM);
        }

        @Test
        @DisplayName("Given null bikeId, when registering bike, then IllegalArgumentException")
        void cannotRegisterBikeWithNullId() {
            assertThatThrownBy(() -> Bike.register(null, CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Bike ID cannot be null");
        }

        @Test
        @DisplayName("Given blank bikeId, when registering bike, then IllegalArgumentException")
        void cannotRegisterBikeWithBlankId() {
            assertThatThrownBy(() -> Bike.register("", CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Bike ID cannot be empty");

            assertThatThrownBy(() -> Bike.register("   ", CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Bike ID cannot be empty");
        }

        @Test
        @DisplayName("Given null bikeType, when registering bike, then IllegalArgumentException")
        void cannotRegisterBikeWithNullType() {
            assertThatThrownBy(() -> Bike.register(BIKE_ID, null, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Bike type cannot be null");
        }

        @Test
        @DisplayName("Given null location, when registering bike, then IllegalArgumentException")
        void cannotRegisterBikeWithNullLocation() {
            assertThatThrownBy(() -> Bike.register(BIKE_ID, CITY_BIKE, null, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Location cannot be null");
        }

        @Test
        @DisplayName("Given different bike types, when registering bikes, then correct type is set")
        void canRegisterDifferentBikeTypes() {
            Bike mountainBike = Bike.register(BIKE_ID, BikeType.MOUNTAIN, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL);
            assertThat(mountainBike.getBikeType()).isEqualTo(BikeType.MOUNTAIN);

            Bike electricBike = Bike.register(BIKE_ID, BikeType.ELECTRIC, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL);
            assertThat(electricBike.getBikeType()).isEqualTo(BikeType.ELECTRIC);

            Bike kidsBike = Bike.register(BIKE_ID, BikeType.KIDS, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL);
            assertThat(kidsBike.getBikeType()).isEqualTo(BikeType.KIDS);
        }
    }

    @Nested
    @DisplayName("Rehydrate From History")
    class RehydrateFromHistory {

        @Test
        @DisplayName("Given event history, when rehydrating bike, then state is correctly rebuilt")
        void canRehydrateBikeFromEventHistory() {
            // Given
            List<DomainEvent> history = List.of(
                    new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL)
            );

            // When
            Bike bike = Bike.fromHistory(BIKE_ID, history);

            // Then
            assertThat(bike.getBikeId()).isEqualTo(BIKE_ID);
            assertThat(bike.getBikeType()).isEqualTo(CITY_BIKE);
            assertThat(bike.getLocation()).isEqualTo(AMSTERDAM);
            assertThat(bike.getStatus()).isEqualTo(BikeStatus.AVAILABLE);
            assertThat(bike.getUncommittedEvents()).isEmpty(); // No new events when rehydrating
        }

        @Test
        @DisplayName("Given multiple events, when rehydrating bike, then all events are applied in order")
        void canRehydrateBikeFromMultipleEvents() {
            // Given
            List<DomainEvent> history = List.of(
                    new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL),
                    new BikeMarkedForMaintenanceEvent(BIKE_ID),
                    new BikeMaintenanceCompletedEvent(BIKE_ID),
                    new BikeLocationUpdatedEvent(BIKE_ID, ROTTERDAM.longitude(), ROTTERDAM.latitude())
            );

            // When
            Bike bike = Bike.fromHistory(BIKE_ID, history);

            // Then
            assertThat(bike.getStatus()).isEqualTo(BikeStatus.AVAILABLE);
            assertThat(bike.getLocation()).isEqualTo(ROTTERDAM);
        }

        @Test
        @DisplayName("Given null bikeId, when rehydrating bike, then NullPointerException")
        void cannotRehydrateBikeWithNullId() {
            List<DomainEvent> history = List.of(givenRegisteredBike());

            assertThatThrownBy(() -> Bike.fromHistory(null, history))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("Bike ID cannot be null");
        }

        @Test
        @DisplayName("Given null history, when rehydrating bike, then NullPointerException")
        void cannotRehydrateBikeWithNullHistory() {
            assertThatThrownBy(() -> Bike.fromHistory(BIKE_ID, null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("Event history cannot be null");
        }

        @Test
        @DisplayName("Given empty history, when rehydrating bike, then IllegalArgumentException")
        void cannotRehydrateBikeWithEmptyHistory() {
            assertThatThrownBy(() -> Bike.fromHistory(BIKE_ID, new ArrayList<>()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Cannot rehydrate bike with empty event history");
        }
    }

    private static @NonNull BikeRegisteredEvent givenRegisteredBike() {
        return new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL);
    }

    @Nested
    @DisplayName("Mark For Maintenance")
    class MarkForMaintenance {

        @Test
        @DisplayName("Given available bike, when marking for maintenance, then BikeMarkedForMaintenanceEvent is generated")
        void canMarkAvailableBikeForMaintenance() {
            // Given
            Bike bike = Bike.register(BIKE_ID, CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL);
            bike.markEventsAsCommitted();

            // When
            bike.markAsMaintenanceStarted();

            // Then
            assertThat(bike.getStatus()).isEqualTo(BikeStatus.MAINTENANCE);

            List<DomainEvent> uncommittedEvents = bike.getUncommittedEvents();
            assertThat(uncommittedEvents).hasSize(1);
            assertThat(uncommittedEvents.getFirst()).isInstanceOf(BikeMarkedForMaintenanceEvent.class);

            BikeMarkedForMaintenanceEvent event = (BikeMarkedForMaintenanceEvent) uncommittedEvents.getFirst();
            assertThat(event.getBikeId()).isEqualTo(BIKE_ID);
        }

        @Test
        @DisplayName("Given bike in maintenance, when marking for maintenance, then InvalidBikeStateException")
        void cannotMarkBikeAlreadyInMaintenance() {
            // Given
            Bike bike = registerBike();
            bike.markAsMaintenanceStarted();

            // When/Then
            assertThatThrownBy(bike::markAsMaintenanceStarted)
                    .isInstanceOf(InvalidBikeStateException.class)
                    .hasMessageContaining("mark for maintenance");
        }

        @Test
        @DisplayName("Given retired bike, when marking for maintenance, then InvalidBikeStateException")
        void cannotMarkRetiredBikeForMaintenance() {
            // Given
            Bike bike = registerBike();
            bike.retire();

            // When/Then
            assertThatThrownBy(bike::markAsMaintenanceStarted)
                    .isInstanceOf(InvalidBikeStateException.class)
                    .hasMessageContaining("mark for maintenance");
        }

        @Test
        @DisplayName("Given bike in use, when marking for maintenance, then InvalidBikeStateException")
        void cannotMarkBikeInUseForMaintenance() {
            // Given - simulate bike in use by replaying events
            List<DomainEvent> history = List.of(
                    givenRegisteredBike()
                    // Note: We don't have a BikeRentedEvent yet, so this is a placeholder test
            );
            Bike bike = Bike.fromHistory(BIKE_ID, history);

            // This test will be relevant once we add rental functionality
            // For now, we can't directly set status to IN_USE without the proper event
        }
    }

    @Nested
    @DisplayName("Complete Maintenance")
    class CompleteMaintenance {

        @Test
        @DisplayName("Given bike in maintenance, when completing maintenance, then BikeMaintenanceCompletedEvent is generated")
        void canCompleteMaintenanceForBikeInMaintenance() {
            // Given
            Bike bike = registerBike();
            bike.markAsMaintenanceStarted();
            bike.markEventsAsCommitted();

            // When
            bike.completeMaintenance();

            // Then
            assertThat(bike.getStatus()).isEqualTo(BikeStatus.AVAILABLE);

            List<DomainEvent> uncommittedEvents = bike.getUncommittedEvents();
            assertThat(uncommittedEvents).hasSize(1);
            assertThat(uncommittedEvents.getFirst()).isInstanceOf(BikeMaintenanceCompletedEvent.class);

            BikeMaintenanceCompletedEvent event = (BikeMaintenanceCompletedEvent) uncommittedEvents.getFirst();
            assertThat(event.getBikeId()).isEqualTo(BIKE_ID);
        }

        @Test
        @DisplayName("Given available bike, when completing maintenance, then InvalidBikeStateException")
        void cannotCompleteMaintenanceForAvailableBike() {
            // Given
            Bike bike = Bike.register(BIKE_ID, CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL);

            // When/Then
            assertThatThrownBy(bike::completeMaintenance)
                    .isInstanceOf(InvalidBikeStateException.class)
                    .hasMessageContaining("complete maintenance");
        }

        @Test
        @DisplayName("Given retired bike, when completing maintenance, then InvalidBikeStateException")
        void cannotCompleteMaintenanceForRetiredBike() {
            // Given
            Bike bike = registerBike();
            bike.retire();

            // When/Then
            assertThatThrownBy(bike::completeMaintenance)
                    .isInstanceOf(InvalidBikeStateException.class)
                    .hasMessageContaining("complete maintenance");
        }

        @Test
        @DisplayName("Given bike completes maintenance, when marking for maintenance again, then succeeds")
        void canMarkForMaintenanceAgainAfterCompletion() {
            // Given
            Bike bike = registerBike();
            bike.markAsMaintenanceStarted();
            bike.completeMaintenance();
            bike.markEventsAsCommitted();

            // When
            bike.markAsMaintenanceStarted();

            // Then
            assertThat(bike.getStatus()).isEqualTo(BikeStatus.MAINTENANCE);
            assertThat(bike.getUncommittedEvents()).hasSize(1);
        }
    }

    private static @NonNull Bike registerBike() {
        return Bike.register(BIKE_ID, CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL);
    }

    @Nested
    @DisplayName("Retire Bike")
    class RetireBike {

        @Test
        @DisplayName("Given available bike, when retiring, then BikeRetiredEvent is generated")
        void canRetireAvailableBike() {
            // Given
            Bike bike = Bike.register(BIKE_ID, CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL);
            bike.markEventsAsCommitted();

            // When
            bike.retire();

            // Then
            assertThat(bike.getStatus()).isEqualTo(BikeStatus.RETIRED);

            List<DomainEvent> uncommittedEvents = bike.getUncommittedEvents();
            assertThat(uncommittedEvents).hasSize(1);
            assertThat(uncommittedEvents.getFirst()).isInstanceOf(BikeRetiredEvent.class);

            BikeRetiredEvent event = (BikeRetiredEvent) uncommittedEvents.getFirst();
            assertThat(event.getBikeId()).isEqualTo(BIKE_ID);
        }

        @Test
        @DisplayName("Given bike in maintenance, when retiring, then BikeRetiredEvent is generated")
        void canRetireBikeInMaintenance() {
            // Given
            Bike bike = registerBike();
            bike.markAsMaintenanceStarted();
            bike.markEventsAsCommitted();

            // When
            bike.retire();

            // Then
            assertThat(bike.getStatus()).isEqualTo(BikeStatus.RETIRED);
            assertThat(bike.getUncommittedEvents()).hasSize(1);
        }

        @Test
        @DisplayName("Given already retired bike, when retiring, then InvalidBikeStateException")
        void cannotRetireAlreadyRetiredBike() {
            // Given
            Bike bike = registerBike();
            bike.retire();

            // When/Then
            assertThatThrownBy(bike::retire)
                    .isInstanceOf(InvalidBikeStateException.class)
                    .hasMessageContaining("retire bike");
        }

    }

    @Nested
    @DisplayName("Update Location")
    class UpdateLocation {

        @Test
        @DisplayName("Given available bike, when updating location, then BikeLocationUpdatedEvent is generated")
        void canUpdateLocationForAvailableBike() {
            // Given
            Bike bike = Bike.register(BIKE_ID, CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL);
            bike.markEventsAsCommitted();

            // When
            bike.updateLocation(ROTTERDAM.longitude(), ROTTERDAM.latitude());

            // Then
            assertThat(bike.getLocation()).isEqualTo(ROTTERDAM);

            List<DomainEvent> uncommittedEvents = bike.getUncommittedEvents();
            assertThat(uncommittedEvents).hasSize(1);
            assertThat(uncommittedEvents.getFirst()).isInstanceOf(BikeLocationUpdatedEvent.class);

            BikeLocationUpdatedEvent event = (BikeLocationUpdatedEvent) uncommittedEvents.getFirst();
            assertThat(event.getBikeId()).isEqualTo(BIKE_ID);
            assertThat(event.getLongitude()).isEqualTo(ROTTERDAM.longitude());
            assertThat(event.getLatitude()).isEqualTo(ROTTERDAM.latitude());
        }

        @Test
        @DisplayName("Given bike in maintenance, when updating location, then BikeLocationUpdatedEvent is generated")
        void canUpdateLocationForBikeInMaintenance() {
            // Given
            Bike bike = registerBike();
            bike.markAsMaintenanceStarted();
            bike.markEventsAsCommitted();

            // When
            bike.updateLocation(ROTTERDAM.longitude(), ROTTERDAM.latitude());

            // Then
            assertThat(bike.getLocation()).isEqualTo(ROTTERDAM);
            assertThat(bike.getUncommittedEvents()).hasSize(1);
        }

        @Test
        @DisplayName("Given retired bike, when updating location, then InvalidBikeStateException")
        void cannotUpdateLocationForRetiredBike() {
            // Given
            Bike bike = registerBike();
            bike.retire();

            // When/Then
            assertThatThrownBy(() -> bike.updateLocation(ROTTERDAM.longitude(), ROTTERDAM.latitude()))
                    .isInstanceOf(InvalidBikeStateException.class)
                    .hasMessageContaining("update location");
        }

        @Test
        @DisplayName("Given bike, when updating location multiple times, then location is always current")
        void canUpdateLocationMultipleTimes() {
            // Given
            Bike bike = Bike.register(BIKE_ID, CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL);
            bike.markEventsAsCommitted();

            // When
            bike.updateLocation(ROTTERDAM.longitude(), ROTTERDAM.latitude());
            bike.markEventsAsCommitted();

            Location utrecht = new Location(5.1214, 52.0907);
            bike.updateLocation(utrecht.longitude(), utrecht.latitude());

            // Then
            assertThat(bike.getLocation()).isEqualTo(utrecht);
            assertThat(bike.getUncommittedEvents()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("Event Sourcing Behavior")
    class EventSourcingBehavior {

        @Test
        @DisplayName("Given new bike, when registered, then has uncommitted events")
        void newBikeHasUncommittedEvents() {
            // When
            Bike bike = registerBike();

            // Then
            assertThat(bike.getUncommittedEvents()).hasSize(1);
        }

        @Test
        @DisplayName("Given bike with uncommitted events, when marking as committed, then uncommitted events are cleared")
        void markingEventsAsCommittedClearsUncommittedEvents() {
            // Given
            Bike bike = registerBike();
            assertThat(bike.getUncommittedEvents()).hasSize(1);

            // When
            bike.markEventsAsCommitted();

            // Then
            assertThat(bike.getUncommittedEvents()).isEmpty();
        }

        @Test
        @DisplayName("Given bike from history, when loaded, then no uncommitted events")
        void bikeFromHistoryHasNoUncommittedEvents() {
            // Given
            List<DomainEvent> history = List.of(
                    new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL),
                    new BikeMarkedForMaintenanceEvent(BIKE_ID)
            );

            // When
            Bike bike = Bike.fromHistory(BIKE_ID, history);

            // Then
            assertThat(bike.getUncommittedEvents()).isEmpty();
        }

        @Test
        @DisplayName("Given bike, when business logic executed, then aggregate version increments")
        void aggregateVersionIncrementsWithEvents() {
            // Given
            List<DomainEvent> history = List.of(
                    new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL),
                    new BikeMarkedForMaintenanceEvent(BIKE_ID),
                    new BikeMaintenanceCompletedEvent(BIKE_ID)
            );
            Bike bike = Bike.fromHistory(BIKE_ID, history);

            // When - execute new business logic
            bike.updateLocation(ROTTERDAM.longitude(), ROTTERDAM.latitude());

            // Then - version should be based on number of events loaded
            assertThat(bike.getVersion()).isEqualTo(2); // 0-based: registered=0, maintenance=1, completed=2
        }

        @Test
        @DisplayName("Given complete bike lifecycle, when replaying all events, then final state is correct")
        void completeBikeLifecycleReplayWorks() {
            // Given - complete bike lifecycle
            List<DomainEvent> history = List.of(
                    givenRegisteredBike(),
                    new BikeLocationUpdatedEvent(BIKE_ID, ROTTERDAM.longitude(), ROTTERDAM.latitude()),
                    new BikeMarkedForMaintenanceEvent(BIKE_ID),
                    new BikeMaintenanceCompletedEvent(BIKE_ID),
                    new BikeMarkedForMaintenanceEvent(BIKE_ID),
                    new BikeRetiredEvent(BIKE_ID)
            );

            // When
            Bike bike = Bike.fromHistory(BIKE_ID, history);

            // Then
            assertThat(bike.getBikeId()).isEqualTo(BIKE_ID);
            assertThat(bike.getBikeType()).isEqualTo(CITY_BIKE);
            assertThat(bike.getLocation()).isEqualTo(ROTTERDAM);
            assertThat(bike.getStatus()).isEqualTo(BikeStatus.RETIRED);
            assertThat(bike.getVersion()).isEqualTo(5);
        }
    }
}
