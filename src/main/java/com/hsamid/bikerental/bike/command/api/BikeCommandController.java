package com.hsamid.bikerental.bike.command.api;

import com.hsamid.bikerental.bike.command.domain.commands.RegisterBikeCommand;
import com.hsamid.bikerental.common.application.CommandBus;
import com.hsamid.bikerental.common.idempotency.application.IdempotencyService;
import com.hsamid.bikerental.common.idempotency.domain.CachedResponse;
import com.hsamid.bikerental.common.idempotency.domain.IdempotencyKey;
import com.hsamid.bikerental.common.idempotency.exceptions.InvalidIdempotencyKeyException;
import com.hsamid.bikerental.common.valueobjects.bike.BikeType;
import com.hsamid.bikerental.common.valueobjects.bike.Location;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Reactive REST controller for bike commands.
 * WebFlux: All methods return Mono<ResponseEntity<T>> for reactive processing.
 */
@Slf4j
@RestController
@RequestMapping("/api/bikes")
@Validated
public class BikeCommandController {

    public static final String MEDIA_TYPE_V1 = "application/vnd.bikerental.bike-v1+json";
    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    private static final String X_CORRELATION_ID = "X-Correlation-ID";

    private final CommandBus commandBus;
    private final IdempotencyService idempotencyService;

    @Value("${idempotency.ttl:PT24H}")
    private Duration idempotencyTtl;

    public BikeCommandController(
            @Qualifier("simpleBikeCommandBus") CommandBus commandBus,
            IdempotencyService idempotencyService) {
        this.commandBus = commandBus;
        this.idempotencyService = idempotencyService;
    }

    /**
     * Register a new bike with reactive idempotency support.
     *
     * @return Mono of ResponseEntity with bike registration response
     */
    @PostMapping(consumes = MEDIA_TYPE_V1, produces = MEDIA_TYPE_V1)
    public Mono<ResponseEntity<BikeResponse>> registerBike(
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKeyHeader,
            @RequestHeader(value = X_CORRELATION_ID, required = false) String correlationId,
            @Valid @RequestBody RegisterBikeRequest request) {

        String finalCorrelationId = correlationId != null ? correlationId : UUID.randomUUID().toString();

        log.info("Received bike registration request [correlationId={}, idempotencyKey={}]",
                finalCorrelationId, idempotencyKeyHeader);

        return parseIdempotencyKey(idempotencyKeyHeader)
                .flatMap(idempotencyKey ->
                        checkIdempotencyCache(idempotencyKey)
                                .flatMap(cachedResponse -> {
                                    log.info("Returning cached response for idempotency key: {}",
                                            idempotencyKey.getValue());
                                    return Mono.just((ResponseEntity<BikeResponse>) cachedResponse.toResponseEntity());
                                })
                                .switchIfEmpty(
                                        processRequest(request, finalCorrelationId, idempotencyKey)
                                )
                )
                .switchIfEmpty(
                        processRequest(request, finalCorrelationId, null)
                );
    }

    /**
     * Parse and validate idempotency key from header.
     */
    private Mono<IdempotencyKey> parseIdempotencyKey(String header) {
        if (header == null || header.isBlank()) {
            return Mono.empty();
        }

        try {
            IdempotencyKey key = IdempotencyKey.of(header);
            return Mono.just(key);
        } catch (IllegalArgumentException e) {
            log.warn("Invalid idempotency key format: {}", header);
            return Mono.error(new InvalidIdempotencyKeyException(
                    e.getMessage()
            ));
        }
    }

    /**
     * Check idempotency cache for existing response.
     */
    private Mono<CachedResponse> checkIdempotencyCache(IdempotencyKey key) {
        return idempotencyService.get(key);
    }

    /**
     * Process the bike registration request.
     */
    private Mono<ResponseEntity<BikeResponse>> processRequest(
            RegisterBikeRequest request,
            String correlationId,
            IdempotencyKey idempotencyKey) {

        String bikeId = UUID.randomUUID().toString();

        RegisterBikeCommand command = new RegisterBikeCommand(
                bikeId,
                request.bikeType(),
                new Location(request.latitude(), request.longitude()),
                correlationId,
                null
        );

        return Mono.fromRunnable(() -> commandBus.dispatch(command))
                .subscribeOn(Schedulers.boundedElastic())
                .then(Mono.defer(() -> {
                    BikeResponse responseBody = new BikeResponse(
                            bikeId,
                            "Bike registered successfully"
                    );

                    ResponseEntity<BikeResponse> responseEntity = ResponseEntity
                            .status(HttpStatus.CREATED)
                            .header("Location", "/api/bikes/" + bikeId)
                            .body(responseBody);

                    if (idempotencyKey != null) {
                        Map<String, String> headers = new HashMap<>();
                        headers.put("Location", "/api/bikes/" + bikeId);

                        CachedResponse cachedResponse = CachedResponse.from(
                                responseBody,
                                HttpStatus.CREATED,
                                headers
                        );

                        return idempotencyService.put(idempotencyKey, cachedResponse, idempotencyTtl)
                                .doOnSuccess(v ->
                                        log.info("Cached response for idempotency key: {}", idempotencyKey.getValue())
                                )
                                .thenReturn(responseEntity);
                    }

                    return Mono.just(responseEntity);
                }))
                .doOnSuccess(response ->
                        log.info("Successfully registered bike: {} [correlationId={}]", bikeId, correlationId)
                );
    }

    public record RegisterBikeRequest(
            @NotNull(message = "Bike type must not be null")
            BikeType bikeType,

            @Min(value = -90, message = "Latitude must be at least -90")
            @Max(value = 90, message = "Latitude must be at most 90")
            double latitude,

            @Min(value = -180, message = "Longitude must be at least -180")
            @Max(value = 180, message = "Longitude must be at most 180")
            double longitude
    ) {}

    public record BikeResponse(String bikeId, String message) {}
}