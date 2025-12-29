package com.hsamid.bikerental.common.idempotency.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import com.fasterxml.jackson.databind.jsontype.PolymorphicTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.hsamid.bikerental.common.idempotency.domain.CachedResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Redis configuration for idempotency caching.
 */
@Configuration
@Slf4j
public class RedisConfiguration {

    /**
     * Configure ReactiveRedisTemplate for CachedResponse objects.
     */
    @Bean
    public ReactiveRedisTemplate<String, CachedResponse> reactiveIdempotencyRedisTemplate(
            ReactiveRedisConnectionFactory connectionFactory) {

        log.info("Configuring reactive Redis template for idempotency caching");

        // ✅ String serializer for keys
        StringRedisSerializer keySerializer = new StringRedisSerializer();

        // ✅ JSON serializer for values
        Jackson2JsonRedisSerializer<CachedResponse> valueSerializer =
                new Jackson2JsonRedisSerializer<>(createRedisObjectMapper(), CachedResponse.class);

        // ✅ Build serialization context
        RedisSerializationContext<String, CachedResponse> serializationContext =
                RedisSerializationContext.<String, CachedResponse>newSerializationContext()
                        .key(keySerializer)
                        .value(valueSerializer)
                        .hashKey(keySerializer)
                        .hashValue(valueSerializer)
                        .build();

        return new ReactiveRedisTemplate<>(connectionFactory, serializationContext);
    }

    /**
     * Create ObjectMapper configured for Redis serialization.
     */
    private ObjectMapper createRedisObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();

        // ✅ Java 8 date/time support
        mapper.registerModule(new JavaTimeModule());

        // ✅ Serialize dates as ISO-8601 strings
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        // ✅ Don't fail on unknown properties
        mapper.configure(
                com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES,
                false
        );

        // ✅ Enable default typing for polymorphic serialization
        PolymorphicTypeValidator typeValidator = BasicPolymorphicTypeValidator.builder()
                .allowIfBaseType(Object.class)
                .allowIfSubType("com.hsamid.bikerental")
                .build();

        mapper.activateDefaultTyping(
                typeValidator,
                ObjectMapper.DefaultTyping.NON_FINAL,
                com.fasterxml.jackson.annotation.JsonTypeInfo.As.PROPERTY
        );

        return mapper;
    }
}