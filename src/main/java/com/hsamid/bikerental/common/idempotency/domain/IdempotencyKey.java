package com.hsamid.bikerental.common.idempotency.domain;

import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.UUID;
import java.util.regex.Pattern;

@Getter
@EqualsAndHashCode
public class IdempotencyKey {

    private static final Pattern UUID_V4_PATTERN = Pattern.compile(
            "^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$",
            Pattern.CASE_INSENSITIVE
    );

    private final String value;

    /**
     * Private constructor - use static factory methods.
     */
    private IdempotencyKey(String value) {
        this.value = value;
    }

    /**
     * Create from string value (with validation).
     *
     * @param value the UUID string
     * @return validated IdempotencyKey
     * @throws IllegalArgumentException if invalid format
     */
    public static IdempotencyKey of(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Idempotency key cannot be blank");
        }

        String normalized = value.toLowerCase().trim();

        if (!UUID_V4_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "Idempotency key must be a valid UUID v4 format: " + value
            );
        }

        return new IdempotencyKey(normalized);
    }

    @Override
    public String toString() {
        return value;
    }
}
