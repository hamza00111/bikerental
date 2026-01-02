package com.hsamid.bikerental.user.query.config;

import com.hsamid.bikerental.common.messaging.EventBus;
import com.hsamid.bikerental.user.command.application.UserRegistrationSaga;
import com.hsamid.bikerental.user.command.application.VerificationEmailNotifier;
import com.hsamid.bikerental.user.command.domain.events.*;
import com.hsamid.bikerental.user.query.projection.UserCredentialProjection;
import com.hsamid.bikerental.user.query.projection.UserProjection;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration class to register user event handlers with the user-specific event bus.
 * Uses user-context event bus for bounded context isolation.
 */
@Configuration
@Slf4j
public class UserEventHandlerConfiguration {

    private final EventBus userEventBus;
    private final UserProjection userProjection;
    private final UserCredentialProjection credentialProjection;
    private final UserRegistrationSaga userRegistrationSaga;
    private final VerificationEmailNotifier verificationEmailNotifier;

    public UserEventHandlerConfiguration(
            @Qualifier("userEventBus") EventBus userEventBus,
            UserProjection userProjection,
            UserCredentialProjection credentialProjection,
            UserRegistrationSaga userRegistrationSaga,
            VerificationEmailNotifier verificationEmailNotifier) {
        this.userEventBus = userEventBus;
        this.userProjection = userProjection;
        this.credentialProjection = credentialProjection;
        this.userRegistrationSaga = userRegistrationSaga;
        this.verificationEmailNotifier = verificationEmailNotifier;
    }

    @PostConstruct
    public void registerEventHandlers() {
        log.info("Registering User event handlers with user event bus...");

        // Register user projection to update read models
        userEventBus.subscribe(UserRegisteredEvent.class, userProjection);
        userEventBus.subscribe(VerificationTokenGeneratedEvent.class, userProjection);
        userEventBus.subscribe(UserEmailVerifiedEvent.class, userProjection);
        userEventBus.subscribe(VerificationEmailSentEvent.class, userProjection);

        // Register credential projection to handle password storage separately
        userEventBus.subscribe(UserRegisteredEvent.class, credentialProjection);

        // Register registration saga to generate verification token
        userEventBus.subscribe(UserRegisteredEvent.class, userRegistrationSaga);

        // Register email verification saga to handle email sending
        userEventBus.subscribe(VerificationTokenGeneratedEvent.class, verificationEmailNotifier);
        userEventBus.subscribe(UserEmailVerifiedEvent.class, verificationEmailNotifier);

        log.info("User Event handlers registered successfully (4 events for projection, 1 for credentials, 1 for registration saga, 2 events for email notifier)");
    }
}
