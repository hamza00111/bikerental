package com.hsamid.bikerental.auth.config;


import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "security")
@Data
public class SecurityConfigProperties {

    private boolean requireForwardedForHeader;
}
