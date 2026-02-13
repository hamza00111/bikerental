package com.hsamid.bikerental.bike.command;

import com.hsamid.bikerental.bike.command.application.BikeCommandHandler;
import com.hsamid.bikerental.bike.command.application.SimpleBikeCommandBus;
import com.hsamid.bikerental.bike.command.domain.commands.*;
import com.hsamid.bikerental.bike.command.domain.events.*;
import com.hsamid.bikerental.bike.command.domain.exception.BikeAlreadyExistsException;
import com.hsamid.bikerental.bike.command.domain.exception.InvalidBikeStateException;
import com.hsamid.bikerental.common.application.LoggingCommandInterceptor;
import com.hsamid.bikerental.common.messaging.EventBus;
import com.hsamid.bikerental.common.messaging.EventHandler;
import com.hsamid.bikerental.common.domain.Command;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.domain.EventStore;
import com.hsamid.bikerental.common.domain.exception.AggregateNotFoundException;
import com.hsamid.bikerental.common.valueobjects.Money;
import com.hsamid.bikerental.common.valueobjects.bike.BikeType;
import com.hsamid.bikerental.common.valueobjects.bike.Location;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.hsamid.bikerental.common.messaging.EventContext;

import java.util.List;
import java.util.UUID;

@DisplayName("SimpleBikeCommandBus Fixture Tests")
class SimpleBikeCommandBusTest {

    private static final String BIKE_ID = "bikeId-1234";
    private static final BikeType CITY_BIKE = BikeType.CITY;
    private static final Location AMSTERDAM = new Location(4.9041, 52.3676);
    private static final String MODEL = "City Cruiser 3000";
    private static final String DESCRIPTION = "Comfortable city bike with basket";
    private static final Money PRICE_PER_HOUR = Money.of(5.0, "EUR");
    private static final Money PRICE_PER_DAY = Money.of(30.0, "EUR");
    private static final String IMAGE_URL = "https://example.com/bike.jpg";
    private static final UUID CORRELATION_ID = UUID.randomUUID();

    @Nested
    @DisplayName("Register Bike")
    class RegisterBike {

        @Test
        @DisplayName("Given no prior activity, when RegisterBikeCommand, then BikeRegisteredEvent")
        void canRegisterBike() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterBikeCommand(BIKE_ID, CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL, CORRELATION_ID.toString(), null, null))
                    .expectEvents(getBikeRegisteredEvent());
        }

        @Test
        @DisplayName("Given bike already registered, when RegisterBikeCommand, then BikeAlreadyExistsException")
        void cannotRegisterBikeTwice() {
            fixture()
                    .given(getBikeRegisteredEvent())
                    .when(new RegisterBikeCommand(BIKE_ID, CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL, CORRELATION_ID.toString(), null, null))
                    .expectException(BikeAlreadyExistsException.class);
        }

        @Test
        @DisplayName("Given null bikeId, when RegisterBikeCommand, then IllegalArgumentException")
        void cannotRegisterBikeWithNullId() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterBikeCommand(null, CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL, CORRELATION_ID.toString(), null, null))
                    .expectException(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Given null bikeType, when RegisterBikeCommand, then IllegalArgumentException")
        void cannotRegisterBikeWithNullType() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterBikeCommand(BIKE_ID, null, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL, CORRELATION_ID.toString(), null, null))
                    .expectException(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Given null model, when RegisterBikeCommand, then IllegalArgumentException")
        void cannotRegisterBikeWithNullModel() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterBikeCommand(BIKE_ID, CITY_BIKE, AMSTERDAM, null, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL, CORRELATION_ID.toString(), null, null))
                    .expectException(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Given null pricePerHour, when RegisterBikeCommand, then IllegalArgumentException")
        void cannotRegisterBikeWithNullPricePerHour() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterBikeCommand(BIKE_ID, CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, null, PRICE_PER_DAY, IMAGE_URL, CORRELATION_ID.toString(), null, null))
                    .expectException(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Given null pricePerDay, when RegisterBikeCommand, then IllegalArgumentException")
        void cannotRegisterBikeWithNullPricePerDay() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterBikeCommand(BIKE_ID, CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, null, IMAGE_URL, CORRELATION_ID.toString(), null, null))
                    .expectException(IllegalArgumentException.class);
        }
    }

    private static @NonNull BikeRegisteredEvent getBikeRegisteredEvent() {
        return new BikeRegisteredEvent(
                BIKE_ID,
                CITY_BIKE,
                AMSTERDAM,
                MODEL,
                DESCRIPTION,
                PRICE_PER_HOUR,
                PRICE_PER_DAY,
                IMAGE_URL
        );
    }

    @Nested
    @DisplayName("Mark Bike for Maintenance")
    class MarkBikeForMaintenance {

        @Test
        @DisplayName("Given registered bike, when MarkBikeForMaintenanceCommand, then BikeMarkedForMaintenanceEvent")
        void canMarkAvailableBikeForMaintenance() {
            fixture()
                    .given(getBikeRegisteredEvent())
                    .when(new MarkBikeForMaintenanceCommand(BIKE_ID, CORRELATION_ID.toString(), null, null))
                    .expectEvents(new BikeMarkedForMaintenanceEvent(BIKE_ID));
        }

        @Test
        @DisplayName("Given no bike, when MarkBikeForMaintenanceCommand, then AggregateNotFoundException")
        void cannotMarkNonExistentBikeForMaintenance() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new MarkBikeForMaintenanceCommand(BIKE_ID, CORRELATION_ID.toString(), null, null))
                    .expectException(AggregateNotFoundException.class);
        }

        @Test
        @DisplayName("Given bike in maintenance, when MarkBikeForMaintenanceCommand, then InvalidBikeStateException")
        void cannotMarkBikeAlreadyInMaintenance() {
            fixture()
                    .given(
                            getBikeRegisteredEvent(),
                            new BikeMarkedForMaintenanceEvent(BIKE_ID)
                    )
                    .when(new MarkBikeForMaintenanceCommand(BIKE_ID, CORRELATION_ID.toString(), null, null))
                    .expectException(InvalidBikeStateException.class);
        }

        @Test
        @DisplayName("Given retired bike, when MarkBikeForMaintenanceCommand, then InvalidBikeStateException")
        void cannotMarkRetiredBikeForMaintenance() {
            fixture()
                    .given(
                            getBikeRegisteredEvent(),
                            new BikeRetiredEvent(BIKE_ID)
                    )
                    .when(new MarkBikeForMaintenanceCommand(BIKE_ID, CORRELATION_ID.toString(), null, null))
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
                            getBikeRegisteredEvent(),
                            new BikeMarkedForMaintenanceEvent(BIKE_ID)
                    )
                    .when(new CompleteBikeMaintenanceCommand(BIKE_ID, CORRELATION_ID.toString(), null, null))
                    .expectEvents(new BikeMaintenanceCompletedEvent(BIKE_ID));
        }

        @Test
        @DisplayName("Given no bike, when CompleteBikeMaintenanceCommand, then AggregateNotFoundException")
        void cannotCompleteMaintenanceForNonExistentBike() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new CompleteBikeMaintenanceCommand(BIKE_ID, CORRELATION_ID.toString(), null, null))
                    .expectException(AggregateNotFoundException.class);
        }

        @Test
        @DisplayName("Given available bike, when CompleteBikeMaintenanceCommand, then InvalidBikeStateException")
        void cannotCompleteMaintenanceForAvailableBike() {
            fixture()
                    .given(getBikeRegisteredEvent())
                    .when(new CompleteBikeMaintenanceCommand(BIKE_ID, CORRELATION_ID.toString(), null, null))
                    .expectException(InvalidBikeStateException.class);
        }

        @Test
        @DisplayName("Given retired bike, when CompleteBikeMaintenanceCommand, then InvalidBikeStateException")
        void cannotCompleteMaintenanceForRetiredBike() {
            fixture()
                    .given(
                            getBikeRegisteredEvent(),
                            new BikeRetiredEvent(BIKE_ID)
                    )
                    .when(new CompleteBikeMaintenanceCommand(BIKE_ID, CORRELATION_ID.toString(), null, null))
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
                    .given(getBikeRegisteredEvent())
                    .when(new RetireBikeCommand(BIKE_ID, CORRELATION_ID.toString(), null, null))
                    .expectEvents(new BikeRetiredEvent(BIKE_ID));
        }

        @Test
        @DisplayName("Given bike in maintenance, when RetireBikeCommand, then BikeRetiredEvent")
        void canRetireBikeInMaintenance() {
            fixture()
                    .given(
                            getBikeRegisteredEvent(),
                            new BikeMarkedForMaintenanceEvent(BIKE_ID)
                    )
                    .when(new RetireBikeCommand(BIKE_ID, CORRELATION_ID.toString(), null, null))
                    .expectEvents(new BikeRetiredEvent(BIKE_ID));
        }

        @Test
        @DisplayName("Given no bike, when RetireBikeCommand, then AggregateNotFoundException")
        void cannotRetireNonExistentBike() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RetireBikeCommand(BIKE_ID, CORRELATION_ID.toString(), null, null))
                    .expectException(AggregateNotFoundException.class);
        }

        @Test
        @DisplayName("Given retired bike, when RetireBikeCommand, then InvalidBikeStateException")
        void cannotRetireAlreadyRetiredBike() {
            fixture()
                    .given(
                            getBikeRegisteredEvent(),
                            new BikeRetiredEvent(BIKE_ID)
                    )
                    .when(new RetireBikeCommand(BIKE_ID, CORRELATION_ID.toString(), null, null))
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
                    .given(getBikeRegisteredEvent())
                    .when(new UpdateBikeLocationCommand(BIKE_ID, 4.9041, 52.3676, CORRELATION_ID.toString(), null, null))
                    .expectEvents(new BikeLocationUpdatedEvent(BIKE_ID, 4.9041, 52.3676));
        }

        @Test
        @DisplayName("Given bike in maintenance, when UpdateBikeLocationCommand, then BikeLocationUpdatedEvent")
        void canUpdateLocationForBikeInMaintenance() {
            fixture()
                    .given(
                            getBikeRegisteredEvent(),
                            new BikeMarkedForMaintenanceEvent(BIKE_ID)
                    )
                    .when(new UpdateBikeLocationCommand(BIKE_ID, 5.0, 53.0, CORRELATION_ID.toString(), null, null))
                    .expectEvents(new BikeLocationUpdatedEvent(BIKE_ID, 5.0, 53.0));
        }

        @Test
        @DisplayName("Given no bike, when UpdateBikeLocationCommand, then AggregateNotFoundException")
        void cannotUpdateLocationForNonExistentBike() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new UpdateBikeLocationCommand(BIKE_ID, 4.9041, 52.3676, CORRELATION_ID.toString(), null, null))
                    .expectException(AggregateNotFoundException.class);
        }

        @Test
        @DisplayName("Given retired bike, when UpdateBikeLocationCommand, then InvalidBikeStateException")
        void cannotUpdateLocationForRetiredBike() {
            fixture()
                    .given(
                            getBikeRegisteredEvent(),
                            new BikeRetiredEvent(BIKE_ID)
                    )
                    .when(new UpdateBikeLocationCommand(BIKE_ID, 4.9041, 52.3676, CORRELATION_ID.toString(), null, null))
                    .expectException(InvalidBikeStateException.class);
        }

        @Test
        @DisplayName("Given null bikeId, when UpdateBikeLocationCommand, then IllegalArgumentException")
        void cannotUpdateLocationWithNullBikeId() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new UpdateBikeLocationCommand(null, 4.9041, 52.3676, CORRELATION_ID.toString(), null, null))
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
                            getBikeRegisteredEvent(),
                            new BikeMarkedForMaintenanceEvent(BIKE_ID),
                            new BikeMaintenanceCompletedEvent(BIKE_ID)
                    )
                    .when(new MarkBikeForMaintenanceCommand(BIKE_ID, CORRELATION_ID.toString(), null, null))
                    .expectEvents(new BikeMarkedForMaintenanceEvent(BIKE_ID))
                    .expectVersion(2);
        }

        @Test
        @DisplayName("Given new bike, when registering, then version is -1")
        void usesMinusOneVersionForNewAggregate() {
            fixture()
                    .givenNoPriorActivity()
                    .when(new RegisterBikeCommand(BIKE_ID, CITY_BIKE, AMSTERDAM, MODEL, DESCRIPTION, PRICE_PER_HOUR, PRICE_PER_DAY, IMAGE_URL, CORRELATION_ID.toString(), null, null))
                    .expectEvents(getBikeRegisteredEvent())
                    .expectVersion(-1);
        }
    }

    private BikeCommandBusFixture fixture() {
        return new BikeCommandBusFixture();
    }

    /**
     * Test fixture that uses SimpleBikeCommandBus to dispatch commands.
     * This ensures that command validation happens before handler execution,
     * matching the production flow.
     */
    private static class BikeCommandBusFixture {
        private static final String TEST_CORRELATION_ID = "test-correlation-id";

        private final InMemoryEventStore eventStore = new InMemoryEventStore();
        private final InMemoryEventBus eventBus = new InMemoryEventBus();
        private final BikeCommandHandler commandHandler = new BikeCommandHandler(eventStore, eventBus);
        private final SimpleBikeCommandBus commandBus = new SimpleBikeCommandBus(commandHandler, new LoggingCommandInterceptor());

        private String aggregateId;
        private Exception caughtException;

        BikeCommandBusFixture() {
            EventContext.setCorrelationId(TEST_CORRELATION_ID);
        }

        BikeCommandBusFixture givenNoPriorActivity() {
            eventStore.clear();
            eventBus.clear();
            return this;
        }

        BikeCommandBusFixture given(DomainEvent... events) {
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
                } else if (events[0] instanceof BikeDetailsUpdatedEvent detailsUpdatedEvent) {
                    this.aggregateId = detailsUpdatedEvent.getBikeId();
                } else if (events[0] instanceof BikePricingUpdatedEvent pricingUpdatedEvent) {
                    this.aggregateId = pricingUpdatedEvent.getBikeId();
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
        BikeCommandBusFixture when(Command command) {
            this.caughtException = null;

            try {
                if (!(command instanceof BikeCommand)) {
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

        BikeCommandBusFixture expectEvents(DomainEvent... expectedEvents) {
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
                    assertEqual("model", exp.getModel(), act.getModel());
                    assertEqual("description", exp.getDescription(), act.getDescription());
                    assertEqual("pricePerHour", exp.getPricePerHour(), act.getPricePerHour());
                    assertEqual("pricePerDay", exp.getPricePerDay(), act.getPricePerDay());
                    assertEqual("imageUrl", exp.getImageUrl(), act.getImageUrl());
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
                case BikeDetailsUpdatedEvent exp -> {
                    BikeDetailsUpdatedEvent act = (BikeDetailsUpdatedEvent) actual;
                    assertEqual("bikeId", exp.getBikeId(), act.getBikeId());
                    assertEqual("model", exp.getModel(), act.getModel());
                    assertEqual("description", exp.getDescription(), act.getDescription());
                    assertEqual("imageUrl", exp.getImageUrl(), act.getImageUrl());
                }
                case BikePricingUpdatedEvent exp -> {
                    BikePricingUpdatedEvent act = (BikePricingUpdatedEvent) actual;
                    assertEqual("bikeId", exp.getBikeId(), act.getBikeId());
                    assertEqual("pricePerHour", exp.getPricePerHour(), act.getPricePerHour());
                    assertEqual("pricePerDay", exp.getPricePerDay(), act.getPricePerDay());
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
        public List<DomainEvent> getEventsByGlobalSequence(long fromSequence, long toSequence) {
            return List.of();
        }

        @Override
        public long getLatestGlobalSequence() {
            return 0;
        }

        @Override
        public Long getGlobalSequenceByEventId(String eventId) {
            // For test purposes, find event by ID and return a mock sequence
            for (List<DomainEvent> events : eventsByAggregate.values()) {
                for (int i = 0; i < events.size(); i++) {
                    if (events.get(i).getEventId().equals(eventId)) {
                        return (long) (i + 1);
                    }
                }
            }
            return null;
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
