package com.hsamid.bikerental.user.query.config;

import com.hsamid.bikerental.common.messaging.EventBus;
import com.hsamid.bikerental.user.command.domain.events.UserRegisteredEvent;
import com.hsamid.bikerental.user.query.projection.UserProjection;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;

@Configuration
@Slf4j
public class UserEventHandlerConfiguration {

    private final EventBus eventBus;
    private final UserProjection userProjection;

    public UserEventHandlerConfiguration(EventBus eventBus, UserProjection userProjection) {
        this.eventBus = eventBus;
        this.userProjection = userProjection;
    }

    @PostConstruct
    public void registerEventHandlers() {
        log.info("Registering User event handlers...");

        eventBus.subscribe(UserRegisteredEvent.class, userProjection);

        log.info("User Event handlers registered successfully");
    }
}
