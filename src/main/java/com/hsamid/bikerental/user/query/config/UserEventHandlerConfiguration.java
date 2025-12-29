package com.hsamid.bikerental.user.query.config;

import com.hsamid.bikerental.common.messaging.EventBus;
import com.hsamid.bikerental.user.command.application.VerificationEmailNotifier;
import com.hsamid.bikerental.user.command.domain.events.*;
import com.hsamid.bikerental.user.query.projection.UserCredentialProjection;
import com.hsamid.bikerental.user.query.projection.UserProjection;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

@Configuration
@Slf4j
public class UserEventHandlerConfiguration {

    private final EventBus eventBus;
    private final UserProjection userProjection;
    private final UserCredentialProjection credentialProjection;
    private final VerificationEmailNotifier verificationEmailNotifier;

    public UserEventHandlerConfiguration(
            EventBus eventBus,
            UserProjection userProjection,
            UserCredentialProjection credentialProjection,
            VerificationEmailNotifier verificationEmailNotifier) {
        this.eventBus = eventBus;
        this.userProjection = userProjection;
        this.credentialProjection = credentialProjection;
        this.verificationEmailNotifier = verificationEmailNotifier;
    }

    @PostConstruct
    public void registerEventHandlers() {
        log.info("Registering User event handlers...");

        // Register user projection to update read models
        eventBus.subscribe(UserRegisteredEvent.class, userProjection);
        eventBus.subscribe(VerificationTokenGeneratedEvent.class, userProjection);
        eventBus.subscribe(UserEmailVerifiedEvent.class, userProjection);
        eventBus.subscribe(VerificationEmailSentEvent.class, userProjection);

        // Register credential projection to handle password storage separately
        eventBus.subscribe(UserRegisteredEvent.class, credentialProjection);

        // Register email verification saga to handle email sending
        eventBus.subscribe(VerificationTokenGeneratedEvent.class, verificationEmailNotifier);
        eventBus.subscribe(UserEmailVerifiedEvent.class, verificationEmailNotifier);

        log.info("User Event handlers registered successfully (4 events for projection, 1 for credentials, 2 events for saga)");
    }
}
