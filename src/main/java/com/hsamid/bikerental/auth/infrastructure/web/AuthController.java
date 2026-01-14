package com.hsamid.bikerental.auth.infrastructure.web;

import com.hsamid.bikerental.auth.application.AuthService;
import com.hsamid.bikerental.auth.config.SecurityConfigProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
@Validated
@Slf4j
public class AuthController {

    private final AuthService authService;

    @Value("${security.require-forwarded-for:true}")
    private boolean requireForwardedFor;


    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping(value = "/login", produces = "application/vnd.bikerental.auth-v1+json")
    public ResponseEntity<AuthService.LoginResponse> login(@Valid @RequestBody LoginRequest loginRequest,
                                                                 @RequestHeader(name = "X-Correlation-ID", required = false) String correlationId,
                                                                 @RequestHeader(name = "X-Forwarded-For", required = false) String ipAddress,
                                                                 @RequestHeader("User-Agent") String userAgent) {
        if (correlationId == null) {
            correlationId = generateCorrelationId();
        }

        validateIpAddress(ipAddress);
        log.info("Received login request [correlationId={}]", correlationId);
        return ResponseEntity.ok(authService.login(loginRequest.email(), loginRequest.password(), ipAddress, userAgent));

    }

    @PostMapping(value = "/refresh", produces = "application/vnd.bikerental.auth-v1+json")
    public ResponseEntity<AuthService.RefreshTokenResponse> refresh(@Valid @RequestBody RefreshTokenRequest refreshTokenRequest,
                                                                          @RequestHeader(name = "X-Correlation-ID", required = false) String correlationId,
                                                                          @RequestHeader(name = "X-Forwarded-For", required = false) String ipAddress) {
        if (correlationId == null) {
            correlationId = generateCorrelationId();
        }
        validateIpAddress(ipAddress);
        log.info("Received refresh token request [correlationId={}]", correlationId);

        return ResponseEntity.ok(authService.refreshAccessToken(refreshTokenRequest.refreshToken(), ipAddress));
    }

    @PostMapping(value = "/logout", produces = "application/vnd.bikerental.auth-v1+json")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequest refreshTokenRequest,
                                             @RequestHeader("X-Correlation-ID") String correlationId) {
        if (correlationId == null) {
            correlationId = generateCorrelationId();
        }
        authService.logout(refreshTokenRequest.refreshToken());
        log.info("Received logout request {} from user", correlationId);
        return ResponseEntity.ok()
                .build();
    }

    private void validateIpAddress(String ipAddress) {
        if (requireForwardedFor && (ipAddress == null || ipAddress.isBlank())) {
            throw new IllegalArgumentException("X-Forwarded-For header is required");
        }
    }


    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    public record RefreshTokenRequest(@NotBlank String refreshToken) {
    }

    private String generateCorrelationId() {
        return UUID.randomUUID().toString();
    }
}
