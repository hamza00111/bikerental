package com.hsamid.bikerental.command.bike.domain;

import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.valueobjects.BikeStatus;
import com.hsamid.bikerental.common.valueobjects.BikeType;
import com.hsamid.bikerental.common.valueobjects.Location;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Bike aggregate.
 * Tests follow the Given-When-Then pattern for event sourcing.
 */
class BikeTest {

    @Test
    void testRegisterNewBike_GeneratesBikeRegisteredEvent() {
        // Given
        String bikeId = "bike-123";
        BikeType bikeType = BikeType.MOUNTAIN;
        Location location = new Location(40.7128, -74.0060);

        // When
        Bike bike = new Bike(bikeId, bikeType, location);

        // Then
        List<DomainEvent> events = bike.getUncommittedEvents();
        assertEquals(1, events.size(), "Should generate exactly one event");

        DomainEvent event = events.get(0);
        assertTrue(event instanceof BikeRegisteredEvent, "Event should be BikeRegisteredEvent");

        BikeRegisteredEvent registeredEvent = (BikeRegisteredEvent) event;
        assertEquals(bikeId, registeredEvent.getBikeId());
        assertEquals(bikeType, registeredEvent.getBikeType());
        assertEquals(location, registeredEvent.getLocation());
    }

    @Test
    void testRegisterNewBike_SetsCorrectInitialState() {
        // Given
        String bikeId = "bike-123";
        BikeType bikeType = BikeType.CITY;
        Location location = new Location(51.5074, -0.1278);

        // When
        Bike bike = new Bike(bikeId, bikeType, location);

        // Then
        assertEquals(bikeId, bike.getBikeId());
        assertEquals(bikeType, bike.getBikeType());
        assertEquals(location, bike.getLocation());
        assertEquals(BikeStatus.AVAILABLE, bike.getStatus(), "New bike should be AVAILABLE");
    }

    @Test
    void testRegisterBike_WithNullBikeId_ThrowsException() {
        // Given
        String bikeId = null;
        BikeType bikeType = BikeType.ELECTRIC;
        Location location = new Location(48.8566, 2.3522);

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            new Bike(bikeId, bikeType, location);
        }, "Should throw exception for null bike ID");
    }

    @Test
    void testRegisterBike_WithEmptyBikeId_ThrowsException() {
        // Given
        String bikeId = "";
        BikeType bikeType = BikeType.KIDS;
        Location location = new Location(35.6762, 139.6503);

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            new Bike(bikeId, bikeType, location);
        }, "Should throw exception for empty bike ID");
    }

    @Test
    void testRegisterBike_WithNullBikeType_ThrowsException() {
        // Given
        String bikeId = "bike-456";
        BikeType bikeType = null;
        Location location = new Location(40.4168, -3.7038);

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            new Bike(bikeId, bikeType, location);
        }, "Should throw exception for null bike type");
    }

    @Test
    void testRegisterBike_WithNullLocation_ThrowsException() {
        // Given
        String bikeId = "bike-789";
        BikeType bikeType = BikeType.MOUNTAIN;
        Location location = null;

        // When & Then
        assertThrows(IllegalArgumentException.class, () -> {
            new Bike(bikeId, bikeType, location);
        }, "Should throw exception for null location");
    }

    @Test
    void testLoadFromHistory_ReconstructsAggregateState() {
        // Given - Historical events
        String bikeId = "bike-999";
        BikeType bikeType = BikeType.ELECTRIC;
        Location location = new Location(52.5200, 13.4050);

        BikeRegisteredEvent historicalEvent = new BikeRegisteredEvent(bikeId, bikeType, location);
        List<DomainEvent> history = List.of(historicalEvent);

        // When - Load from history
        Bike bike = new Bike(); // Empty constructor for rehydration
        bike.loadFromHistory(history);

        // Then - Aggregate state should match
        assertEquals(bikeId, bike.getBikeId());
        assertEquals(bikeType, bike.getBikeType());
        assertEquals(location, bike.getLocation());
        assertEquals(BikeStatus.AVAILABLE, bike.getStatus());
        assertEquals(0, bike.getVersion(), "Version should be updated from history");
    }

    @Test
    void testLoadFromHistory_NoUncommittedEvents() {
        // Given
        String bikeId = "bike-111";
        BikeType bikeType = BikeType.CITY;
        Location location = new Location(37.7749, -122.4194);

        BikeRegisteredEvent historicalEvent = new BikeRegisteredEvent(bikeId, bikeType, location);
        List<DomainEvent> history = List.of(historicalEvent);

        // When
        Bike bike = new Bike();
        bike.loadFromHistory(history);

        // Then - No uncommitted events when loading from history
        assertTrue(bike.getUncommittedEvents().isEmpty(),
            "Loading from history should not create uncommitted events");
    }

    @Test
    void testMarkEventsAsCommitted_ClearsUncommittedEvents() {
        // Given
        String bikeId = "bike-222";
        BikeType bikeType = BikeType.MOUNTAIN;
        Location location = new Location(34.0522, -118.2437);

        Bike bike = new Bike(bikeId, bikeType, location);
        assertFalse(bike.getUncommittedEvents().isEmpty(),
            "Should have uncommitted events after creation");

        // When
        bike.markEventsAsCommitted();

        // Then
        assertTrue(bike.getUncommittedEvents().isEmpty(),
            "Uncommitted events should be cleared after marking as committed");
    }

    @Test
    void testAggregateId_SetCorrectly() {
        // Given
        String bikeId = "bike-333";
        BikeType bikeType = BikeType.KIDS;
        Location location = new Location(41.9028, 12.4964);

        // When
        Bike bike = new Bike(bikeId, bikeType, location);

        // Then
        assertEquals(bikeId, bike.getAggregateId(),
            "Aggregate ID should match bike ID");
    }
}
