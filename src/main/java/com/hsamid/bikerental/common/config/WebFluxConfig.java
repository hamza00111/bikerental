package com.hsamid.bikerental.common.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import org.springframework.boot.web.embedded.netty.NettyReactiveWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * WebFlux/Netty configuration for handling timeouts.
 * BCrypt password hashing (strength 12) can take 200-300ms,
 * so we need generous timeouts for authentication endpoints.
 */
@Configuration
public class WebFluxConfig {

    /**
     * Configure Netty server with appropriate timeouts.
     * - Read timeout: 60 seconds (generous for BCrypt + DB queries)
     * - Write timeout: 60 seconds
     * - Idle timeout: 120 seconds
     */
    @Bean
    public WebServerFactoryCustomizer<NettyReactiveWebServerFactory> nettyCustomizer() {
        return factory -> factory.addServerCustomizers(httpServer ->
                httpServer
                        .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 30000)
                        .idleTimeout(Duration.ofSeconds(120))
                        .doOnConnection(conn -> conn
                                .addHandlerLast(new ReadTimeoutHandler(60, TimeUnit.SECONDS))
                                .addHandlerLast(new WriteTimeoutHandler(60, TimeUnit.SECONDS))
                        )
        );
    }
}
