package com.hsamid.bikerental.common.messaging;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.backoff.ExponentialBackOffPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;

import java.util.Map;

/**
 * Configuration for resilient event processing.
 * ResilientEventBus is marked as @Primary to be used instead of InMemoryEventBus.
 *
 * To disable resilient processing and use basic InMemoryEventBus, set:
 * projection.resilience.enabled=false
 */
@Configuration
public class ResilientEventBusConfiguration {

    @Value("${projection.retry.max-attempts:3}")
    private int maxRetryAttempts;

    @Value("${projection.retry.initial-backoff:1000}")
    private long initialBackoffMs;

    @Value("${projection.retry.backoff-multiplier:2.0}")
    private double backoffMultiplier;

    @Value("${projection.retry.max-backoff:10000}")
    private long maxBackoffMs;

    /**
     * Create and configure RetryTemplate for projection error handling.
     * Retries all exceptions up to max attempts, then sends to DLQ.
     */
    @Bean
    public RetryTemplate projectionRetryTemplate() {
        RetryTemplate template = new RetryTemplate();

        // Retry policy - retry all exceptions
        SimpleRetryPolicy retryPolicy = new SimpleRetryPolicy(maxRetryAttempts);
        template.setRetryPolicy(retryPolicy);

        // Exponential backoff policy
        ExponentialBackOffPolicy backOffPolicy = new ExponentialBackOffPolicy();
        backOffPolicy.setInitialInterval(initialBackoffMs);
        backOffPolicy.setMultiplier(backoffMultiplier);
        backOffPolicy.setMaxInterval(maxBackoffMs);
        template.setBackOffPolicy(backOffPolicy);

        return template;
    }
}
