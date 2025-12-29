package com.hsamid.bikerental.common.idempotency.application;

import com.hsamid.bikerental.common.idempotency.domain.CachedResponse;
import com.hsamid.bikerental.common.idempotency.domain.IdempotencyKey;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * Reactive Application Service (Port) for idempotency operations.
 */
public interface IdempotencyService {

    /**
     * Get cached response for an idempotency key.
     *
     * @param key the idempotency key
     * @return Mono of cached response if exists and not expired, empty Mono otherwise
     */
    Mono<CachedResponse> get(IdempotencyKey key);

    /**
     * Cache a response with TTL.
     *
     * @param key the idempotency key
     * @param response the response to cache
     * @param ttl time-to-live duration
     * @return Mono that completes when caching is done
     */
    Mono<Void> put(IdempotencyKey key, CachedResponse response, Duration ttl);

    /**
     * Check if a key exists in cache.
     *
     * @param key the idempotency key
     * @return Mono of true if cached response exists
     */
    default Mono<Boolean> exists(IdempotencyKey key) {
        return get(key).hasElement();
    }
}