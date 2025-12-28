package com.hsamid.bikerental.user.command.api;

import com.hsamid.bikerental.common.application.CommandBus;
import com.hsamid.bikerental.user.command.domain.commands.ResendVerificationEmailCommand;
import com.hsamid.bikerental.user.command.domain.commands.VerifyEmailCommand;
import com.hsamid.bikerental.user.command.domain.exception.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
@Validated
@Slf4j
public class AuthController {

    private static final String MEDIA_TYPE_V1 = "application/vnd.bikerental.auth-v1+json";

    private final CommandBus commandBus;

    public AuthController(@Qualifier("simpleUserCommandBus") CommandBus commandBus) {
        this.commandBus = commandBus;
    }

    /**
     * Verify user email with token.
     */
    @GetMapping("/verify-email")
    public ResponseEntity<VerificationResponse> verifyEmail(
            @RequestParam @NotBlank String userId,
            @RequestParam @NotBlank String token,
            @RequestHeader(value = "X-Correlation-ID", required = false) String correlationId
    ) {
        if (correlationId == null) {
            correlationId = UUID.randomUUID().toString();
        }

        try {
            VerifyEmailCommand command = new VerifyEmailCommand(
                userId, token, correlationId, null
            );

            commandBus.dispatch(command);

            log.info("Email verified successfully for user: {} [correlationId={}]",
                    userId, correlationId);

            return ResponseEntity.ok(new VerificationResponse(
                true,
                "Email verified successfully! You can now login.",
                null
            ));

        } catch (EmailAlreadyVerifiedException e) {
            // Special case: already verified is not an error, return 200 OK with friendly message
            log.warn("Email already verified for user: {}", userId);
            return ResponseEntity.ok(new VerificationResponse(
                true,
                "Your email is already verified. You can login.",
                null
            ));
        }
    }

    /**
     * Resend verification email.
     * POST /api/auth/resend-verification
     */
    @PostMapping(value = "/resend-verification",
                 consumes = MEDIA_TYPE_V1,
                 produces = MEDIA_TYPE_V1)
    public ResponseEntity<ResendVerificationResponse> resendVerification(
            @RequestHeader(value = "X-Correlation-ID", required = false) String correlationId,
            @Valid @RequestBody ResendVerificationRequest request
    ) {
        if (correlationId == null) {
            correlationId = UUID.randomUUID().toString();
        }

        ResendVerificationEmailCommand command = new ResendVerificationEmailCommand(
            request.userId(), correlationId, null
        );

        commandBus.dispatch(command);

        log.info("Verification email resent for user: {} [correlationId={}]",
                request.userId(), correlationId);

        return ResponseEntity.ok(new ResendVerificationResponse(
            true,
            "Verification email sent successfully. Please check your inbox."
        ));
    }

    // DTOs
    public record VerificationResponse(
        boolean success,
        String message,
        String errorCode
    ) {}

    public record ResendVerificationRequest(
        @NotBlank(message = "User ID cannot be blank")
        String userId
    ) {}

    public record ResendVerificationResponse(
        boolean success,
        String message
    ) {}
}
