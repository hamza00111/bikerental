package com.hsamid.bikerental.bike.query.config;

import com.hsamid.bikerental.bike.query.dlq.BikeDLQWriter;
import com.hsamid.bikerental.common.alerting.AlertingService;
import com.hsamid.bikerental.common.domain.EventStore;
import com.hsamid.bikerental.common.messaging.EventBus;
import com.hsamid.bikerental.common.messaging.ResilientEventBus;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.support.RetryTemplate;

/**
 * Configuration for bike context-specific event bus.
 * Creates a dedicated event bus with bike-specific DLQ, enabling clean bounded context separation.
 */
@Configuration
public class BikeEventBusConfiguration {

    @Bean("bikeEventBus")
    public EventBus bikeEventBus(
            @Qualifier("bikeDLQWriter") BikeDLQWriter bikeDLQWriter,
            EventStore<String> eventStore,
            AlertingService alertingService,
            @Qualifier("projectionRetryTemplate") RetryTemplate retryTemplate) {

        return new ResilientEventBus(
            bikeDLQWriter,
            eventStore,
            alertingService,
            retryTemplate
        );
    }
}
