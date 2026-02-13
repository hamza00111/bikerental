package com.hsamid.bikerental.bike.command.api;

import com.hsamid.bikerental.bike.command.domain.commands.*;
import com.hsamid.bikerental.common.application.CommandBus;
import com.hsamid.bikerental.common.idempotency.application.IdempotencyService;
import com.hsamid.bikerental.common.idempotency.domain.CachedResponse;
import com.hsamid.bikerental.common.idempotency.domain.IdempotencyKey;
import com.hsamid.bikerental.common.idempotency.exceptions.InvalidIdempotencyKeyException;
import com.hsamid.bikerental.common.valueobjects.Money;
import com.hsamid.bikerental.common.valueobjects.bike.BikeType;
import com.hsamid.bikerental.common.valueobjects.bike.Location;
import jakarta.validation.Valid;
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
     * Update bike location.
     * PUT /api/bikes/{id}/location
     * Version: 1 (Accept: application/vnd.bikerental.bike-v1+json)
     */
    @PutMapping(value = "/{id}/update-location", produces = MEDIA_TYPE_V1)
    public Mono<ResponseEntity<BikeResponse>> updateBikeLocation(
            @PathVariable("id") String bikeId,
            @RequestParam("lon") double longitude,
            @RequestParam("lat") double latitude,
            @RequestHeader(value = X_CORRELATION_ID, required = false) String correlationId) {

        String finalCorrelationId = correlationId != null ? correlationId : UUID.randomUUID().toString();

        log.info("Received bike location update request [bikeId={}, correlationId={}]",
                bikeId, finalCorrelationId);

        UpdateBikeLocationCommand command = new UpdateBikeLocationCommand(
                bikeId,
                longitude,
                latitude,
                finalCorrelationId,
                null,
                null
        );

        return Mono.fromRunnable(() -> commandBus.dispatch(command))
                .subscribeOn(Schedulers.boundedElastic())
                .then(Mono.defer(() -> {
                    BikeResponse responseBody = new BikeResponse(
                            bikeId,
                            "Bike location updated successfully"
                    );

                    return Mono.just(ResponseEntity.ok(responseBody));
                }))
                .doOnSuccess(response ->
                        log.info("Successfully updated bike location: {} [correlationId={}]",
                                bikeId,
                                finalCorrelationId)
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
                new Location(request.longitude(), request.latitude()),
                request.model(),
                request.description(),
                Money.of(request.pricePerHour().amount(), request.pricePerHour().currency()),
                Money.of(request.pricePerDay().amount(), request.pricePerDay().currency()),
                request.imageUrl(),
                correlationId,
                null,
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

    /**
     * Mark bike as under maintenance.
     * PUT /api/bikes/{id}/maintenance
     * Version: 1 (Accept: application/vnd.bikerental.bike-v1+json)
     */
    @PutMapping(value = "/{id}/maintenance", produces = MEDIA_TYPE_V1)
    public Mono<ResponseEntity<BikeResponse>> maintenanceBike(
            @PathVariable("id") String bikeId,
            @RequestHeader(value = X_CORRELATION_ID, required = false) String correlationId) {

        String finalCorrelationId = correlationId != null ? correlationId : UUID.randomUUID().toString();

        log.info("Received bike maintenance request [bikeId={}, correlationId={}]",
                bikeId, finalCorrelationId);

        MarkBikeForMaintenanceCommand command = new MarkBikeForMaintenanceCommand(
                bikeId,
                finalCorrelationId,
                null,
                null
        );

        return Mono.fromRunnable(() -> commandBus.dispatch(command))
                .subscribeOn(Schedulers.boundedElastic())
                .then(Mono.defer(() -> {
                    BikeResponse responseBody = new BikeResponse(
                            bikeId,
                            "Bike marked as under maintenance"
                    );

                    return Mono.just(ResponseEntity.ok(responseBody));
                }))
                .doOnSuccess(response ->
                        log.info("Successfully marked bike as maintenance: {} [correlationId={}]",
                                bikeId,
                                finalCorrelationId)
                );
    }

    /**
     * Complete maintenance on a bike.
     * PUT /api/bikes/{id}/complete-maintenance
     * Version: 1 (Accept: application/vnd.bikerental.bike-v1+json)
     */
    @PutMapping(value = "/{id}/complete-maintenance", produces = MEDIA_TYPE_V1)
    public Mono<ResponseEntity<BikeResponse>> completeMaintenance(
            @PathVariable("id") String bikeId,
            @RequestHeader(value = X_CORRELATION_ID, required = false) String correlationId) {

        String finalCorrelationId = correlationId != null ? correlationId : UUID.randomUUID().toString();

        log.info("Received request to complete maintenance for bike of id {} [correlationId={}]",
                bikeId, finalCorrelationId);

        CompleteBikeMaintenanceCommand command = new CompleteBikeMaintenanceCommand(
                bikeId,
                finalCorrelationId,
                null,
                null
        );

        return Mono.fromRunnable(() -> commandBus.dispatch(command))
                .subscribeOn(Schedulers.boundedElastic())
                .then(Mono.defer(() -> {
                    BikeResponse responseBody = new BikeResponse(
                            bikeId,
                            "Bike completed maintenance successfully"
                    );

                    return Mono.just(ResponseEntity.ok(responseBody));
                }))
                .doOnSuccess(response ->
                        log.info("Successfully completed maintenance for bike: {} [correlationId={}]",
                                bikeId, finalCorrelationId)
                );
    }

    /**
     * Retire a bike from service.
     * DELETE /api/bikes/{id}/retire
     * Version: 1 (Accept: application/vnd.bikerental.bike-v1+json)
     */
    @DeleteMapping(value = "/{id}/retire", produces = MEDIA_TYPE_V1)
    public Mono<ResponseEntity<BikeResponse>> retireBike(
            @PathVariable("id") String bikeId,
            @RequestHeader(value = X_CORRELATION_ID, required = false) String correlationId) {

        String finalCorrelationId = correlationId != null ? correlationId : UUID.randomUUID().toString();

        log.info("Received request to retire bike of id {} [correlationId={}]",
                bikeId, finalCorrelationId);

        RetireBikeCommand command = new RetireBikeCommand(
                bikeId,
                finalCorrelationId,
                null,
                null
        );

        return Mono.fromRunnable(() -> commandBus.dispatch(command))
                .subscribeOn(Schedulers.boundedElastic())
                .then(Mono.defer(() -> {
                    BikeResponse responseBody = new BikeResponse(
                            bikeId,
                            "Bike retired successfully"
                    );

                    return Mono.just(ResponseEntity.ok(responseBody));
                }))
                .doOnSuccess(response ->
                        log.info("Successfully retired bike: {} [correlationId={}]",
                                bikeId, finalCorrelationId)
                );
    }

    /**
     * Update bike details (model, description, imageUrl).
     * PUT /api/bikes/{id}/details
     * Version: 1 (Accept: application/vnd.bikerental.bike-v1+json)
     */
    @PutMapping(value = "/{id}/details", consumes = MEDIA_TYPE_V1, produces = MEDIA_TYPE_V1)
    public Mono<ResponseEntity<BikeResponse>> updateBikeDetails(
            @PathVariable("id") String bikeId,
            @Valid @RequestBody UpdateBikeDetailsRequest request,
            @RequestHeader(value = X_CORRELATION_ID, required = false) String correlationId) {

        String finalCorrelationId = correlationId != null ? correlationId : UUID.randomUUID().toString();

        log.info("Received request to update bike details [bikeId={}, correlationId={}]",
                bikeId, finalCorrelationId);

        UpdateBikeDetailsCommand command = new UpdateBikeDetailsCommand(
                bikeId,
                request.model(),
                request.description(),
                request.imageUrl(),
                finalCorrelationId,
                null,
                null
        );

        return Mono.fromRunnable(() -> commandBus.dispatch(command))
                .subscribeOn(Schedulers.boundedElastic())
                .then(Mono.defer(() -> {
                    BikeResponse responseBody = new BikeResponse(
                            bikeId,
                            "Bike details updated successfully"
                    );

                    return Mono.just(ResponseEntity.ok(responseBody));
                }))
                .doOnSuccess(response ->
                        log.info("Successfully updated bike details: {} [correlationId={}]",
                                bikeId, finalCorrelationId)
                );
    }

    /**
     * Update bike pricing.
     * PUT /api/bikes/{id}/pricing
     * Version: 1 (Accept: application/vnd.bikerental.bike-v1+json)
     */
    @PutMapping(value = "/{id}/pricing", consumes = MEDIA_TYPE_V1, produces = MEDIA_TYPE_V1)
    public Mono<ResponseEntity<BikeResponse>> updateBikePricing(
            @PathVariable("id") String bikeId,
            @Valid @RequestBody UpdateBikePricingRequest request,
            @RequestHeader(value = X_CORRELATION_ID, required = false) String correlationId) {

        String finalCorrelationId = correlationId != null ? correlationId : UUID.randomUUID().toString();

        log.info("Received request to update bike pricing [bikeId={}, correlationId={}]",
                bikeId, finalCorrelationId);

        UpdateBikePricingCommand command = new UpdateBikePricingCommand(
                bikeId,
                Money.of(request.pricePerHour().amount(), request.pricePerHour().currency()),
                Money.of(request.pricePerDay().amount(), request.pricePerDay().currency()),
                finalCorrelationId,
                null,
                null
        );

        return Mono.fromRunnable(() -> commandBus.dispatch(command))
                .subscribeOn(Schedulers.boundedElastic())
                .then(Mono.defer(() -> {
                    BikeResponse responseBody = new BikeResponse(
                            bikeId,
                            "Bike pricing updated successfully"
                    );

                    return Mono.just(ResponseEntity.ok(responseBody));
                }))
                .doOnSuccess(response ->
                        log.info("Successfully updated bike pricing: {} [correlationId={}]",
                                bikeId, finalCorrelationId)
                );
    }

    public record RegisterBikeRequest(
            @NotNull(message = "Bike type must not be null")
            BikeType bikeType,

            double latitude,

            double longitude,

            @NotNull(message = "Model must not be null")
            String model,

            @NotNull(message = "Description must not be null")
            String description,

            @NotNull(message = "Price per hour must not be null")
            PriceRequest pricePerHour,

            @NotNull(message = "Price per day must not be null")
            PriceRequest pricePerDay,

            String imageUrl
    ) {
    }

    public record PriceRequest(
            @NotNull(message = "Amount must not be null")
            Double amount,

            @NotNull(message = "Currency must not be null")
            String currency
    ) {
    }

    public record UpdateBikeDetailsRequest(
            @NotNull(message = "Model must not be null")
            String model,

            @NotNull(message = "Description must not be null")
            String description,

            String imageUrl
    ) {
    }

    public record UpdateBikePricingRequest(
            @NotNull(message = "Price per hour must not be null")
            PriceRequest pricePerHour,

            @NotNull(message = "Price per day must not be null")
            PriceRequest pricePerDay
    ) {
    }

    public record BikeResponse(String bikeId, String message) {
    }
}