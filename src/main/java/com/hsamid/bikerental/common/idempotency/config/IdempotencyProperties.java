package com.hsamid.bikerental.common.idempotency.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@ConfigurationProperties(prefix = "idempotency")
@Data
public class IdempotencyProperties {

    private boolean enabled = true;
    private Duration ttl = Duration.ofHours(24);
    private boolean required = false;
}
