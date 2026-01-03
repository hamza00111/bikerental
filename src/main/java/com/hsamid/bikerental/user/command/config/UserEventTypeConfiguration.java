package com.hsamid.bikerental.user.command.config;

import com.hsamid.bikerental.common.domain.EventTypeRegistry;
import com.hsamid.bikerental.user.command.domain.events.UserEmailVerifiedEvent;
import com.hsamid.bikerental.user.command.domain.events.UserRegisteredEvent;
import com.hsamid.bikerental.user.command.domain.events.VerificationEmailSentEvent;
import com.hsamid.bikerental.user.command.domain.events.VerificationTokenGeneratedEvent;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;

/**
 * Registers all user event types with the EventTypeRegistry at application startup.
 *
 * This configuration ensures user events can be:
 * - Serialized with logical names (not FQCNs)
 * - Deserialized even after package refactoring
 * - Migrated to separate microservices
 */
@Configuration
public class UserEventTypeConfiguration {

    private static final Logger log = LoggerFactory.getLogger(UserEventTypeConfiguration.class);

    private final EventTypeRegistry eventTypeRegistry;

    public UserEventTypeConfiguration(EventTypeRegistry eventTypeRegistry) {
        this.eventTypeRegistry = eventTypeRegistry;
    }

    @PostConstruct
    public void registerUserEvents() {
        log.info("Registering user event types...");

        // Register logical event type mappings
        eventTypeRegistry.register("user.registered.v1", UserRegisteredEvent.class);
        eventTypeRegistry.register("user.verification_token_generated.v1", VerificationTokenGeneratedEvent.class);
        eventTypeRegistry.register("user.verification_email_sent.v1", VerificationEmailSentEvent.class);
        eventTypeRegistry.register("user.email_verified.v1", UserEmailVerifiedEvent.class);

        // Register legacy FQCN mappings for backward compatibility with existing events
        eventTypeRegistry.registerLegacy("com.hsamid.bikerental.user.command.domain.events.UserRegisteredEvent", UserRegisteredEvent.class);
        eventTypeRegistry.registerLegacy("com.hsamid.bikerental.user.command.domain.events.VerificationTokenGeneratedEvent", VerificationTokenGeneratedEvent.class);
        eventTypeRegistry.registerLegacy("com.hsamid.bikerental.user.command.domain.events.VerificationEmailSentEvent", VerificationEmailSentEvent.class);
        eventTypeRegistry.registerLegacy("com.hsamid.bikerental.user.command.domain.events.UserEmailVerifiedEvent", UserEmailVerifiedEvent.class);

        log.info("User event types registered successfully");
    }
}
