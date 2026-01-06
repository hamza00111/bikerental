package com.hsamid.bikerental.common.api;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.hsamid.bikerental.auth.exception.*;
import com.hsamid.bikerental.common.domain.exception.AggregateNotFoundException;
import com.hsamid.bikerental.common.domain.exception.BusinessException;
import com.hsamid.bikerental.common.domain.exception.InvalidCommandException;
import com.hsamid.bikerental.common.idempotency.exceptions.InvalidIdempotencyKeyException;
import com.hsamid.bikerental.user.command.domain.exception.EmailAlreadyVerifiedException;
import com.hsamid.bikerental.user.command.domain.exception.InvalidVerificationTokenException;
import com.hsamid.bikerental.user.command.domain.exception.UserNotFoundException;
import com.hsamid.bikerental.user.command.domain.exception.VerificationTokenExpiredException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;

import java.net.URI;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Global exception handler that returns RFC 7807 Problem Details.
 * Provides meaningful error messages for common issues.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Handle invalid enum values in request body.
     * Example: Sending "mountain" when expecting "MOUNTAIN"
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleHttpMessageNotReadable(HttpMessageNotReadableException ex) {
        log.error("Request parsing error: {}", ex.getMessage());

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            "Invalid request body"
        );
        problemDetail.setTitle("Malformed Request");
        problemDetail.setType(URI.create("https://api.bikerental.com/errors/malformed-request"));

        Throwable cause = ex.getCause();
        if (cause instanceof InvalidFormatException invalidFormat) {
            Class<?> targetType = invalidFormat.getTargetType();

            if (targetType != null && targetType.isEnum()) {
                Object[] enumConstants = targetType.getEnumConstants();
                String validValues = Arrays.stream(enumConstants)
                    .map(Object::toString)
                    .collect(Collectors.joining(", "));

                String fieldName = invalidFormat.getPath().isEmpty() ? "field"
                    : invalidFormat.getPath().getFirst().getFieldName();
                Object invalidValue = invalidFormat.getValue();

                problemDetail.setDetail(
                    String.format(
                        "Invalid value '%s' for field '%s'. Valid values are: %s",
                        invalidValue, fieldName, validValues
                    )
                );
                problemDetail.setProperty("field", fieldName);
                problemDetail.setProperty("invalidValue", invalidValue);
                problemDetail.setProperty("validValues", validValues);
            }
        }

        return problemDetail;
    }

    /**
     * Handle validation errors from @Valid annotations (Spring MVC).
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidationErrors(MethodArgumentNotValidException ex) {
        log.error("Validation error: {}", ex.getMessage());

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            "Validation failed"
        );
        problemDetail.setTitle("Validation Error");
        problemDetail.setType(URI.create("https://api.bikerental.com/errors/validation"));

        var errors = ex.getBindingResult().getFieldErrors().stream()
            .map(error -> String.format("%s: %s", error.getField(), error.getDefaultMessage()))
            .collect(Collectors.toList());

        problemDetail.setProperty("errors", errors);

        return problemDetail;
    }

    /**
     * Handle validation errors from @Valid annotations (Spring WebFlux).
     * WebExchangeBindException is the reactive equivalent of MethodArgumentNotValidException.
     */
    @ExceptionHandler(WebExchangeBindException.class)
    public ProblemDetail handleWebFluxValidationErrors(WebExchangeBindException ex) {
        log.error("Validation error: {}", ex.getMessage());

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            "Validation failed"
        );
        problemDetail.setTitle("Validation Error");
        problemDetail.setType(URI.create("https://api.bikerental.com/errors/validation"));

        var errors = ex.getBindingResult().getFieldErrors().stream()
            .map(error -> String.format("%s: %s", error.getField(), error.getDefaultMessage()))
            .collect(Collectors.toList());

        problemDetail.setProperty("errors", errors);

        return problemDetail;
    }

    /**
     * Handle invalid command exceptions.
     * Returns 400 Bad Request - command validation failed.
     */
    @ExceptionHandler(InvalidCommandException.class)
    public ProblemDetail handleInvalidCommand(InvalidCommandException ex) {
        log.error("Invalid command: {}", ex.getMessage());

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            ex.getMessage()
        );
        problemDetail.setTitle("Invalid Command");
        problemDetail.setType(URI.create("https://api.bikerental.com/errors/invalid-command"));

        return problemDetail;
    }

    /**
     * Handle business rule violations.
     * Returns 422 Unprocessable Entity - request is valid but violates business rules.
     */
    @ExceptionHandler(BusinessException.class)
    public ProblemDetail handleBusinessException(BusinessException ex) {
        log.warn("Business rule violation: {}", ex.getMessage());

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.UNPROCESSABLE_ENTITY,
            ex.getMessage()
        );
        problemDetail.setTitle("Business Rule Violation");
        problemDetail.setType(URI.create("https://api.bikerental.com/errors/business-rule-violation"));
        problemDetail.setProperty("errorCode", ex.getErrorCode());

        return problemDetail;
    }

    /**
     * Handle aggregate not found (404).
     */
    @ExceptionHandler(AggregateNotFoundException.class)
    public ProblemDetail handleAggregateNotFound(AggregateNotFoundException ex) {
        log.warn("Aggregate not found: {}", ex.getMessage());

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.NOT_FOUND,
            ex.getMessage()
        );
        problemDetail.setTitle("Resource Not Found");
        problemDetail.setType(URI.create("https://api.bikerental.com/errors/not-found"));
        problemDetail.setProperty("aggregateType", ex.getAggregateType());
        problemDetail.setProperty("aggregateId", ex.getAggregateId());

        return problemDetail;
    }

    /**
     * Handle illegal argument exceptions (malformed input).
     * Returns 400 Bad Request - client sent invalid data.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleIllegalArgument(IllegalArgumentException ex) {
        log.error("Invalid argument: {}", ex.getMessage());

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            ex.getMessage()
        );
        problemDetail.setTitle("Invalid Input");
        problemDetail.setType(URI.create("https://api.bikerental.com/errors/invalid-input"));

        return problemDetail;
    }

    /**
     * Handle expired verification token exceptions.
     * Returns 400 Bad Request - token has expired.
     */
    @ExceptionHandler(VerificationTokenExpiredException.class)
    public ProblemDetail handleExpiredVerificationToken(VerificationTokenExpiredException ex) {
        log.warn("Verification token expired: {}", ex.getMessage());

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            ex.getMessage()
        );
        problemDetail.setTitle("Invalid Input");
        problemDetail.setType(URI.create("https://api.bikerental.com/errors/invalid-input"));

        return problemDetail;
    }

    /**
     * Handle user not found exceptions.
     * Returns 404 Not Found - user doesn't exist.
     */
    @ExceptionHandler(UserNotFoundException.class)
    public ProblemDetail handleUserNotFound(UserNotFoundException ex) {
        log.warn("User not found: {}", ex.getMessage());

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.NOT_FOUND,
            ex.getMessage()
        );
        problemDetail.setTitle("Resource Not Found");
        problemDetail.setType(URI.create("https://api.bikerental.com/errors/not-found"));

        return problemDetail;
    }

    /**
     * Handle email already verified exceptions.
     * Returns 400 Bad Request - email is already verified.
     */
    @ExceptionHandler(EmailAlreadyVerifiedException.class)
    public ProblemDetail handleEmailAlreadyVerified(EmailAlreadyVerifiedException ex) {
        log.warn("Email already verified: {}", ex.getMessage());

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            ex.getMessage()
        );
        problemDetail.setTitle("Invalid Input");
        problemDetail.setType(URI.create("https://api.bikerental.com/errors/invalid-input"));

        return problemDetail;
    }

    /**
     * Handle generic exceptions as internal server errors.
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGenericException(Exception ex) {
        log.error("Unexpected error", ex);

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "An unexpected error occurred"
        );
        problemDetail.setTitle("Internal Server Error");
        problemDetail.setType(URI.create("https://api.bikerental.com/errors/internal-error"));

        if (log.isDebugEnabled()) {
            problemDetail.setProperty("exceptionType", ex.getClass().getName());
            problemDetail.setProperty("message", ex.getMessage());
        }

        return problemDetail;
    }

    @ExceptionHandler(InvalidIdempotencyKeyException.class)
    public ProblemDetail handleInvalidIdempotencyKey(InvalidIdempotencyKeyException ex) {
        log.warn("Invalid idempotency key: {}", ex.getMessage());
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                ex.getMessage());
        problemDetail.setTitle("Invalid Idempotency Key");
        problemDetail.setType(URI.create("https://api.bikerental.com/errors/invalid-idempotency-key"));

        if (log.isDebugEnabled()) {
            problemDetail.setProperty("exceptionType", ex.getClass().getName());
            problemDetail.setProperty("message", ex.getMessage());
        }

        return problemDetail;
    }

    /**
     * Handle invalid credentials (wrong email/password).
     * Returns 401 Unauthorized.
     */
    @ExceptionHandler(InvalidCredentialsException.class)
    public ProblemDetail handleInvalidCredentials(InvalidCredentialsException ex) {
        log.warn("Invalid credentials: {}", ex.getMessage());

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED,
                ex.getMessage()
        );
        problemDetail.setTitle("Authentication Failed");
        problemDetail.setType(URI.create("https://api.bikerental.com/errors/authentication-failed"));
        problemDetail.setProperty("errorCode", "INVALID_CREDENTIALS");

        return problemDetail;
    }

    /**
     * Handle account not verified exceptions.
     * Returns 403 Forbidden.
     */
    @ExceptionHandler(AccountNotVerifiedException.class)
    public ProblemDetail handleAccountNotVerified(AccountNotVerifiedException ex) {
        log.warn("Account not verified: {}", ex.getMessage());

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.FORBIDDEN,
                ex.getMessage()
        );
        problemDetail.setTitle("Account Not Verified");
        problemDetail.setType(URI.create("https://api.bikerental.com/errors/account-not-verified"));
        problemDetail.setProperty("errorCode", "ACCOUNT_NOT_VERIFIED");

        return problemDetail;
    }

    /**
     * Handle account suspended exceptions.
     * Returns 403 Forbidden.
     */
    @ExceptionHandler(AccountSuspendedException.class)
    public ProblemDetail handleAccountSuspended(AccountSuspendedException ex) {
        log.warn("Account suspended: {}", ex.getMessage());

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.FORBIDDEN,
                ex.getMessage()
        );
        problemDetail.setTitle("Account Suspended");
        problemDetail.setType(URI.create("https://api.bikerental.com/errors/account-suspended"));
        problemDetail.setProperty("errorCode", "ACCOUNT_SUSPENDED");

        return problemDetail;
    }

    /**
     * Handle expired token exceptions.
     * Returns 401 Unauthorized.
     */
    @ExceptionHandler(RefreshTokenExpiredException.class)
    public ProblemDetail handleTokenExpired(RefreshTokenExpiredException ex) {
        log.warn("Token expired: {}", ex.getMessage());

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED,
                ex.getMessage()
        );
        problemDetail.setTitle("Token Expired");
        problemDetail.setType(URI.create("https://api.bikerental.com/errors/token-expired"));
        problemDetail.setProperty("errorCode", "TOKEN_EXPIRED");

        return problemDetail;
    }

    /**
     * Handle invalid token exceptions.
     * Returns 401 Unauthorized.
     */
    @ExceptionHandler(InvalidVerificationTokenException.class)
    public ProblemDetail handleInvalidToken(InvalidVerificationTokenException ex) {
        log.warn("Invalid token: {}", ex.getMessage());

        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED,
                ex.getMessage()
        );
        problemDetail.setTitle("Invalid Token");
        problemDetail.setType(URI.create("https://api.bikerental.com/errors/invalid-token"));
        problemDetail.setProperty("errorCode", "INVALID_TOKEN");

        return problemDetail;
    }

    @ExceptionHandler(RefreshTokenNotFoundException.class)
    public ProblemDetail handleRefreshTokenNotFound(RefreshTokenNotFoundException ex) {
        log.warn("Refresh token not found: {}", ex.getMessage());
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED,
                ex.getMessage()
        );
        problemDetail.setTitle("Invalid Token");
        problemDetail.setType(URI.create("https://api.bikerental.com/errors/invalid-token"));
        problemDetail.setProperty("errorCode", "REFRESH_TOKEN_NOT_FOUND");

        return problemDetail;
    }


}
