package com.hsamid.bikerental.user.query.config;

import com.hsamid.bikerental.common.alerting.AlertingService;
import com.hsamid.bikerental.common.domain.EventStore;
import com.hsamid.bikerental.common.messaging.EventBus;
import com.hsamid.bikerental.common.messaging.ResilientEventBus;
import com.hsamid.bikerental.user.query.dlq.UserDLQWriter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.retry.support.RetryTemplate;

/**
 * Configuration for user context-specific event bus.
 * Creates a dedicated event bus with user-specific DLQ, enabling clean bounded context separation.
 * Marked as @Primary to maintain backward compatibility.
 */
@Configuration
public class UserEventBusConfiguration {

    @Bean("userEventBus")
    @Primary
    public EventBus userEventBus(
            @Qualifier("userDLQWriter") UserDLQWriter userDLQWriter,
            EventStore<String> eventStore,
            AlertingService alertingService,
            @Qualifier("projectionRetryTemplate") RetryTemplate retryTemplate) {

        return new ResilientEventBus(
            userDLQWriter,
            eventStore,
            alertingService,
            retryTemplate
        );
    }
}
