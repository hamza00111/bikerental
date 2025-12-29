package com.hsamid.bikerental.user.command.api;

import com.hsamid.bikerental.common.application.CommandBus;
import com.hsamid.bikerental.common.idempotency.application.IdempotencyService;
import com.hsamid.bikerental.common.idempotency.domain.CachedResponse;
import com.hsamid.bikerental.common.idempotency.domain.IdempotencyKey;
import com.hsamid.bikerental.common.idempotency.exceptions.InvalidIdempotencyKeyException;
import com.hsamid.bikerental.user.command.domain.commands.RegisterUserCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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
 * Reactive REST controller for user commands with idempotency support.
 */
@RestController
@RequestMapping("/api/users")
@Validated
@Slf4j
public class UserCommandController {

    public static final String MEDIA_TYPE_V1 = "application/vnd.bikerental.user-v1+json";
    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    private static final String X_CORRELATION_ID = "X-Correlation-ID";

    private final CommandBus commandBus;
    private final IdempotencyService idempotencyService;

    @Value("${idempotency.ttl:PT24H}")
    private Duration idempotencyTtl;

    public UserCommandController(
            @Qualifier("simpleUserCommandBus") CommandBus commandBus,
            IdempotencyService idempotencyService) {
        this.commandBus = commandBus;
        this.idempotencyService = idempotencyService;
    }

    /**
     * Register a new user with reactive idempotency support.
     *
     * @return Mono of ResponseEntity with user registration response
     */
    @PostMapping(consumes = MEDIA_TYPE_V1, produces = MEDIA_TYPE_V1)
    public Mono<ResponseEntity<UserRegistrationResponse>> registerUser(
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKeyHeader,
            @RequestHeader(value = X_CORRELATION_ID, required = false) String correlationId,
            @Valid @RequestBody RegisterUserRequest request
    ) {
        String finalCorrelationId = correlationId != null ? correlationId : UUID.randomUUID().toString();

        log.info("Received user registration request [userId={}, correlationId={}, idempotencyKey={}]",
                request.userId(), finalCorrelationId, idempotencyKeyHeader);

        return parseIdempotencyKey(idempotencyKeyHeader)
                .flatMap(idempotencyKey ->
                        checkIdempotencyCache(idempotencyKey)
                                .flatMap(cachedResponse -> {
                                    log.info("Returning cached response for idempotency key: {}",
                                            idempotencyKey.getValue());
                                    return Mono.just((ResponseEntity<UserRegistrationResponse>) cachedResponse.toResponseEntity());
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
     * Process the user registration request.
     */
    private Mono<ResponseEntity<UserRegistrationResponse>> processRequest(
            RegisterUserRequest request,
            String correlationId,
            IdempotencyKey idempotencyKey) {

        RegisterUserCommand command = new RegisterUserCommand(
                request.userId(),
                request.firstName(),
                request.lastName(),
                request.email(),
                request.password(),
                correlationId,
                null
        );

        return Mono.fromRunnable(() -> commandBus.dispatch(command))
                .subscribeOn(Schedulers.boundedElastic())
                .then(Mono.defer(() -> {
                    UserRegistrationResponse responseBody = new UserRegistrationResponse(
                            request.userId(),
                            "An email has been sent to " + request.email() + " for verification."
                    );

                    ResponseEntity<UserRegistrationResponse> responseEntity = ResponseEntity
                            .status(HttpStatus.CREATED)
                            .header("Location", "/api/users/" + request.userId())
                            .body(responseBody);

                    if (idempotencyKey != null) {
                        Map<String, String> headers = new HashMap<>();
                        headers.put("Location", "/api/users/" + request.userId());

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
                        log.info("Successfully registered user: {} [correlationId={}]", request.userId(), correlationId)
                );
    }

    public record RegisterUserRequest(
            @NotBlank(message = "UserId should not be blank")
            String userId,

            @NotBlank(message = "First name should not be blank")
            String firstName,

            @NotBlank(message = "Last name should not be blank")
            String lastName,

            @NotBlank(message = "Email should not be blank")
            String email,

            @Size(min = 8, message = "Password should be at least 8 characters long")
            String password) {
    }

    public record UserRegistrationResponse(String userId, String message) {

    }
}
