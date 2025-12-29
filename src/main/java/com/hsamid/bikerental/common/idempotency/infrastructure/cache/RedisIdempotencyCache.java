package com.hsamid.bikerental.common.idempotency.infrastructure.cache;

import com.hsamid.bikerental.common.idempotency.application.IdempotencyService;
import com.hsamid.bikerental.common.idempotency.domain.CachedResponse;
import com.hsamid.bikerental.common.idempotency.domain.IdempotencyKey;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Reactive Redis implementation of IdempotencyService.
 */
@Slf4j
@Component
public class RedisIdempotencyCache implements IdempotencyService {

    private static final String KEY_PREFIX = "idempotency:";

    private final ReactiveRedisTemplate<String, CachedResponse> reactiveRedisTemplate;

    public RedisIdempotencyCache(
            ReactiveRedisTemplate<String, CachedResponse> reactiveRedisTemplate) {
        this.reactiveRedisTemplate = reactiveRedisTemplate;
    }

    @Override
    public Mono<CachedResponse> get(IdempotencyKey key) {
        String redisKey = buildRedisKey(key);

        return reactiveRedisTemplate.opsForValue()
                .get(redisKey)
                .doOnNext(response ->
                        log.debug("Cache hit for idempotency key: {}", key.getValue()))
                .doOnError(error ->
                        log.error("Error retrieving from Redis for key: {}", key.getValue(), error))
                .switchIfEmpty(Mono.defer(() -> {
                    log.debug("Cache miss for idempotency key: {}", key.getValue());
                    return Mono.empty();
                }))
                .onErrorResume(error -> {
                    log.error("Redis error, proceeding without cache", error);
                    return Mono.empty();
                });
    }

    @Override
    public Mono<Void> put(IdempotencyKey key, CachedResponse response, Duration ttl) {
        String redisKey = buildRedisKey(key);

        response.setExpiresAt(LocalDateTime.now().plus(ttl));

        return reactiveRedisTemplate.opsForValue()
                .set(redisKey, response, ttl)
                .doOnSuccess(success ->
                        log.info("Cached response for idempotency key: {} (TTL: {})",
                                key.getValue(), ttl))
                .doOnError(error ->
                        log.error("Error storing in Redis for key: {}", key.getValue(), error))
                .onErrorResume(error -> {
                    log.error("Redis error, proceeding without caching", error);
                    return Mono.empty();
                })
                .then();
    }

    @Override
    public Mono<Void> remove(IdempotencyKey key) {
        String redisKey = buildRedisKey(key);

        return reactiveRedisTemplate.delete(redisKey)
                .doOnSuccess(deleted ->
                        log.debug("Removed cached response for key: {}", key.getValue()))
                .doOnError(error ->
                        log.error("Error removing from Redis for key: {}", key.getValue(), error))
                .onErrorResume(error -> Mono.empty())
                .then();
    }

    /**
     * Build Redis key with namespace prefix.
     */
    private String buildRedisKey(IdempotencyKey key) {
        return KEY_PREFIX + key.getValue();
    }
}