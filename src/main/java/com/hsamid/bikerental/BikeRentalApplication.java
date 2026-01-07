package com.hsamid.bikerental;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.reactive.ReactiveUserDetailsServiceAutoConfiguration;

/**
 * Main Spring Boot application for the Bike Rental System.
 * This application implements:
 * - CQRS (Command Query Responsibility Segregation)
 * - Event Sourcing
 * - Domain-Driven Design (DDD)
 * Architecture:
 * - Command Side: Handles write operations via aggregates and event store
 * - Query Side: Handles read operations via denormalized read models
 * - Event Bus: Decouples command side from query side
 */
@SpringBootApplication(exclude = {ReactiveUserDetailsServiceAutoConfiguration.class})
public class BikeRentalApplication {

    public static void main(String[] args) {
        SpringApplication.run(BikeRentalApplication.class, args);
    }
}
