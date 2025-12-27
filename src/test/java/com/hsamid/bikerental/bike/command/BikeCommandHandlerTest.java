package com.hsamid.bikerental.bike.command;

import com.hsamid.bikerental.bike.command.application.BikeCommandHandler;
import com.hsamid.bikerental.bike.command.domain.commands.CompleteBikeMaintenanceCommand;
import com.hsamid.bikerental.bike.command.domain.commands.MarkBikeForMaintenanceCommand;
import com.hsamid.bikerental.bike.command.domain.commands.RegisterBikeCommand;
import com.hsamid.bikerental.bike.command.domain.commands.RetireBikeCommand;
import com.hsamid.bikerental.bike.command.domain.commands.UpdateBikeLocationCommand;
import com.hsamid.bikerental.bike.command.domain.events.*;
import com.hsamid.bikerental.bike.command.domain.exception.BikeAlreadyExistsException;
import com.hsamid.bikerental.bike.command.domain.exception.InvalidBikeStateException;
import com.hsamid.bikerental.common.messaging.EventBus;
import com.hsamid.bikerental.common.messaging.EventHandler;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.domain.EventStore;
import com.hsamid.bikerental.common.domain.exception.AggregateNotFoundException;
import com.hsamid.bikerental.common.valueobjects.bike.BikeType;
import com.hsamid.bikerental.common.valueobjects.bike.Location;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

@DisplayName("BikeCommandHandler Fixture Tests")
class BikeCommandHandlerTest {

    private static final String BIKE_ID = "bikeId-1234";
    private static final BikeType CITY_BIKE = BikeType.CITY;
    private static final Location AMSTERDAM = new Location(52.3676, 4.9041);
    private static final UUID CORRELATION_ID = UUID.randomUUID();

    @Nested
    @DisplayName("Register Bike")
    class RegisterBike {

        @Test
        @DisplayName("Given no prior activity, when RegisterBikeCommand, then BikeRegisteredEvent")
        void canRegisterBike() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterBikeCommand(BIKE_ID, CITY_BIKE, AMSTERDAM, CORRELATION_ID.toString(), null))
                    .expectEvents(new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM));
        }

        @Test
        @DisplayName("Given bike already registered, when RegisterBikeCommand, then BikeAlreadyExistsException")
        void cannotRegisterBikeTwice() {
            fixture()
                    .given(new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM))
                    .when(new RegisterBikeCommand(BIKE_ID, CITY_BIKE, AMSTERDAM, CORRELATION_ID.toString(), null))
                    .expectException(BikeAlreadyExistsException.class);
        }

        @Test
        @DisplayName("Given null bikeId, when RegisterBikeCommand, then IllegalArgumentException")
        void cannotRegisterBikeWithNullId() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterBikeCommand(null, CITY_BIKE, AMSTERDAM, CORRELATION_ID.toString(), null))
                    .expectException(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Given null bikeType, when RegisterBikeCommand, then IllegalArgumentException")
        void cannotRegisterBikeWithNullType() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterBikeCommand(BIKE_ID, null, AMSTERDAM, CORRELATION_ID.toString(), null))
                    .expectException(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Mark Bike for Maintenance")
    class MarkBikeForMaintenance {

        @Test
        @DisplayName("Given registered bike, when MarkBikeForMaintenanceCommand, then BikeMarkedForMaintenanceEvent")
        void canMarkAvailableBikeForMaintenance() {
            fixture()
                    .given(new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM))
                    .when(new MarkBikeForMaintenanceCommand(BIKE_ID, CORRELATION_ID.toString(), null))
                    .expectEvents(new BikeMarkedForMaintenanceEvent(BIKE_ID));
        }

        @Test
        @DisplayName("Given no bike, when MarkBikeForMaintenanceCommand, then AggregateNotFoundException")
        void cannotMarkNonExistentBikeForMaintenance() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new MarkBikeForMaintenanceCommand(BIKE_ID, CORRELATION_ID.toString(), null))
                    .expectException(AggregateNotFoundException.class);
        }

        @Test
        @DisplayName("Given bike in maintenance, when MarkBikeForMaintenanceCommand, then InvalidBikeStateException")
        void cannotMarkBikeAlreadyInMaintenance() {
            fixture()
                    .given(
                            new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM),
                            new BikeMarkedForMaintenanceEvent(BIKE_ID)
                    )
                    .when(new MarkBikeForMaintenanceCommand(BIKE_ID, CORRELATION_ID.toString(), null))
                    .expectException(InvalidBikeStateException.class);
        }

        @Test
        @DisplayName("Given retired bike, when MarkBikeForMaintenanceCommand, then InvalidBikeStateException")
        void cannotMarkRetiredBikeForMaintenance() {
            fixture()
                    .given(
                            new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM),
                            new BikeRetiredEvent(BIKE_ID)
                    )
                    .when(new MarkBikeForMaintenanceCommand(BIKE_ID, CORRELATION_ID.toString(), null))
                    .expectException(InvalidBikeStateException.class);
        }
    }

    @Nested
    @DisplayName("Complete Bike Maintenance")
    class CompleteBikeMaintenance {

        @Test
        @DisplayName("Given bike in maintenance, when CompleteBikeMaintenanceCommand, then BikeMaintenanceCompletedEvent")
        void canCompleteMaintenanceForBikeInMaintenance() {
            fixture()
                    .given(
                            new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM),
                            new BikeMarkedForMaintenanceEvent(BIKE_ID)
                    )
                    .when(new CompleteBikeMaintenanceCommand(BIKE_ID, CORRELATION_ID.toString(), null))
                    .expectEvents(new BikeMaintenanceCompletedEvent(BIKE_ID));
        }

        @Test
        @DisplayName("Given no bike, when CompleteBikeMaintenanceCommand, then AggregateNotFoundException")
        void cannotCompleteMaintenanceForNonExistentBike() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new CompleteBikeMaintenanceCommand(BIKE_ID, CORRELATION_ID.toString(), null))
                    .expectException(AggregateNotFoundException.class);
        }

        @Test
        @DisplayName("Given available bike, when CompleteBikeMaintenanceCommand, then InvalidBikeStateException")
        void cannotCompleteMaintenanceForAvailableBike() {
            fixture()
                    .given(new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM))
                    .when(new CompleteBikeMaintenanceCommand(BIKE_ID, CORRELATION_ID.toString(), null))
                    .expectException(InvalidBikeStateException.class);
        }

        @Test
        @DisplayName("Given retired bike, when CompleteBikeMaintenanceCommand, then InvalidBikeStateException")
        void cannotCompleteMaintenanceForRetiredBike() {
            fixture()
                    .given(
                            new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM),
                            new BikeRetiredEvent(BIKE_ID)
                    )
                    .when(new CompleteBikeMaintenanceCommand(BIKE_ID, CORRELATION_ID.toString(), null))
                    .expectException(InvalidBikeStateException.class);
        }
    }

    @Nested
    @DisplayName("Retire Bike")
    class RetireBike {

        @Test
        @DisplayName("Given available bike, when RetireBikeCommand, then BikeRetiredEvent")
        void canRetireAvailableBike() {
            fixture()
                    .given(new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM))
                    .when(new RetireBikeCommand(BIKE_ID, CORRELATION_ID.toString(), null))
                    .expectEvents(new BikeRetiredEvent(BIKE_ID));
        }

        @Test
        @DisplayName("Given bike in maintenance, when RetireBikeCommand, then BikeRetiredEvent")
        void canRetireBikeInMaintenance() {
            fixture()
                    .given(
                            new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM),
                            new BikeMarkedForMaintenanceEvent(BIKE_ID)
                    )
                    .when(new RetireBikeCommand(BIKE_ID, CORRELATION_ID.toString(), null))
                    .expectEvents(new BikeRetiredEvent(BIKE_ID));
        }

        @Test
        @DisplayName("Given no bike, when RetireBikeCommand, then AggregateNotFoundException")
        void cannotRetireNonExistentBike() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RetireBikeCommand(BIKE_ID, CORRELATION_ID.toString(), null))
                    .expectException(AggregateNotFoundException.class);
        }

        @Test
        @DisplayName("Given retired bike, when RetireBikeCommand, then InvalidBikeStateException")
        void cannotRetireAlreadyRetiredBike() {
            fixture()
                    .given(
                            new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM),
                            new BikeRetiredEvent(BIKE_ID)
                    )
                    .when(new RetireBikeCommand(BIKE_ID, CORRELATION_ID.toString(), null))
                    .expectException(InvalidBikeStateException.class);
        }
    }

    @Nested
    @DisplayName("Update Bike Location")
    class UpdateBikeLocation {

        @Test
        @DisplayName("Given available bike, when UpdateBikeLocationCommand, then BikeLocationUpdatedEvent")
        void canUpdateLocationForAvailableBike() {
            fixture()
                    .given(new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM))
                    .when(new UpdateBikeLocationCommand(BIKE_ID, 4.9041, 52.3676, CORRELATION_ID.toString(), null))
                    .expectEvents(new BikeLocationUpdatedEvent(BIKE_ID, 4.9041, 52.3676));
        }

        @Test
        @DisplayName("Given bike in maintenance, when UpdateBikeLocationCommand, then BikeLocationUpdatedEvent")
        void canUpdateLocationForBikeInMaintenance() {
            fixture()
                    .given(
                            new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM),
                            new BikeMarkedForMaintenanceEvent(BIKE_ID)
                    )
                    .when(new UpdateBikeLocationCommand(BIKE_ID, 5.0, 53.0, CORRELATION_ID.toString(), null))
                    .expectEvents(new BikeLocationUpdatedEvent(BIKE_ID, 5.0, 53.0));
        }

        @Test
        @DisplayName("Given no bike, when UpdateBikeLocationCommand, then AggregateNotFoundException")
        void cannotUpdateLocationForNonExistentBike() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new UpdateBikeLocationCommand(BIKE_ID, 4.9041, 52.3676, CORRELATION_ID.toString(), null))
                    .expectException(AggregateNotFoundException.class);
        }

        @Test
        @DisplayName("Given retired bike, when UpdateBikeLocationCommand, then InvalidBikeStateException")
        void cannotUpdateLocationForRetiredBike() {
            fixture()
                    .given(
                            new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM),
                            new BikeRetiredEvent(BIKE_ID)
                    )
                    .when(new UpdateBikeLocationCommand(BIKE_ID, 4.9041, 52.3676, CORRELATION_ID.toString(), null))
                    .expectException(InvalidBikeStateException.class);
        }

        @Test
        @DisplayName("Given null bikeId, when UpdateBikeLocationCommand, then IllegalArgumentException")
        void cannotUpdateLocationWithNullBikeId() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new UpdateBikeLocationCommand(null, 4.9041, 52.3676, CORRELATION_ID.toString(), null))
                    .expectException(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Event Sourcing and Versioning")
    class EventSourcingAndVersioning {

        @Test
        @DisplayName("Given multiple events, when command executed, then correct version is used")
        void usesCorrectVersionForOptimisticLocking() {
            fixture()
                    .given(
                            new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM),
                            new BikeMarkedForMaintenanceEvent(BIKE_ID),
                            new BikeMaintenanceCompletedEvent(BIKE_ID)
                    )
                    .when(new MarkBikeForMaintenanceCommand(BIKE_ID, CORRELATION_ID.toString(), null))
                    .expectEvents(new BikeMarkedForMaintenanceEvent(BIKE_ID))
                    .expectVersion(2);
        }

        @Test
        @DisplayName("Given new bike, when registering, then version is -1")
        void usesMinusOneVersionForNewAggregate() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterBikeCommand(BIKE_ID, CITY_BIKE, AMSTERDAM, CORRELATION_ID.toString(), null))
                    .expectEvents(new BikeRegisteredEvent(BIKE_ID, CITY_BIKE, AMSTERDAM))
                    .expectVersion(-1);
        }
    }

    private BikeCommandHandlerFixture fixture() {
        return new BikeCommandHandlerFixture();
    }

    private static class BikeCommandHandlerFixture {
        private final InMemoryEventStore eventStore = new InMemoryEventStore();
        private final InMemoryEventBus eventBus = new InMemoryEventBus();
        private final BikeCommandHandler commandHandler = new BikeCommandHandler(eventStore, eventBus);

        private String aggregateId;
        private Exception caughtException;

        BikeCommandHandlerFixture givenNoPriorActivity() {
            eventStore.clear();
            eventBus.clear();
            return this;
        }

        BikeCommandHandlerFixture given(DomainEvent... events) {
            if (events.length > 0) {
                if (events[0] instanceof BikeRegisteredEvent registeredEvent) {
                    this.aggregateId = registeredEvent.getBikeId();
                } else if (events[0] instanceof BikeMarkedForMaintenanceEvent maintenanceEvent) {
                    this.aggregateId = maintenanceEvent.getBikeId();
                } else if (events[0] instanceof BikeMaintenanceCompletedEvent completedEvent) {
                    this.aggregateId = completedEvent.getBikeId();
                } else if (events[0] instanceof BikeRetiredEvent retiredEvent) {
                    this.aggregateId = retiredEvent.getBikeId();
                } else if (events[0] instanceof BikeLocationUpdatedEvent locationUpdatedEvent) {
                    this.aggregateId = locationUpdatedEvent.getBikeId();
                }

                eventStore.givenEvents(aggregateId, List.of(events));
            }
            eventBus.clear();
            return this;
        }

        BikeCommandHandlerFixture when(Object command) {
            this.caughtException = null;

            try {
                switch (command) {
                    case RegisterBikeCommand cmd -> {
                        this.aggregateId = cmd.bikeId();
                        commandHandler.handleRegisterBike(cmd);
                    }
                    case UpdateBikeLocationCommand cmd -> {
                        this.aggregateId = cmd.bikeId();
                        commandHandler.handleUpdateBikeLocation(cmd);
                    }
                    case MarkBikeForMaintenanceCommand cmd -> {
                        this.aggregateId = cmd.bikeId();
                        commandHandler.handleMarkForMaintenance(cmd);
                    }
                    case CompleteBikeMaintenanceCommand cmd -> {
                        this.aggregateId = cmd.bikeId();
                        commandHandler.handleCompleteMaintenance(cmd);
                    }
                    case RetireBikeCommand cmd -> {
                        this.aggregateId = cmd.bikeId();
                        commandHandler.handleRetireBikeCommand(cmd);
                    }
                    default -> throw new IllegalArgumentException("Unknown command: " + command.getClass());
                }
            } catch (Exception e) {
                this.caughtException = e;
            }

            return this;
        }

        BikeCommandHandlerFixture expectEvents(DomainEvent... expectedEvents) {
            if (caughtException != null) {
                throw new AssertionError("Expected events but got exception: " + caughtException.getMessage(), caughtException);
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
            switch (expected) {
                case BikeRegisteredEvent exp -> {
                    BikeRegisteredEvent act = (BikeRegisteredEvent) actual;
                    assertEqual("bikeId", exp.getBikeId(), act.getBikeId());
                    assertEqual("bikeType", exp.getBikeType(), act.getBikeType());
                    assertEqual("location", exp.getLocation(), act.getLocation());
                }
                case BikeLocationUpdatedEvent exp -> {
                    BikeLocationUpdatedEvent act = (BikeLocationUpdatedEvent) actual;
                    assertEqual("bikeId", exp.getBikeId(), act.getBikeId());
                    assertEqual("latitude", exp.getLatitude(), act.getLatitude());
                    assertEqual("longitude", exp.getLongitude(), act.getLongitude());
                }
                case BikeMarkedForMaintenanceEvent exp -> {
                    BikeMarkedForMaintenanceEvent act = (BikeMarkedForMaintenanceEvent) actual;
                    assertEqual("bikeId", exp.getBikeId(), act.getBikeId());
                }
                case BikeMaintenanceCompletedEvent exp -> {
                    BikeMaintenanceCompletedEvent act = (BikeMaintenanceCompletedEvent) actual;
                    assertEqual("bikeId", exp.getBikeId(), act.getBikeId());
                }
                case BikeRetiredEvent exp -> {
                    BikeRetiredEvent act = (BikeRetiredEvent) actual;
                    assertEqual("bikeId", exp.getBikeId(), act.getBikeId());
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
}