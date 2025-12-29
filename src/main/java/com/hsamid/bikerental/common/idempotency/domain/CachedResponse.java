package com.hsamid.bikerental.common.idempotency.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Value Object representing a cached HTTP response.
 * Stored in Redis for idempotency.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CachedResponse implements Serializable {

    private int statusCode;
    private Object body;

    @Builder.Default
    private Map<String, String> headers = new HashMap<>();

    private LocalDateTime expiresAt;

    /**
     * Convert to Spring ResponseEntity.
     */
    public ResponseEntity<?> toResponseEntity() {
        var builder = ResponseEntity.status(statusCode);

        if (headers != null) {
            headers.forEach(builder::header);
        }

        return builder.body(body);
    }

    /**
     * Create from response data.
     */
    public static CachedResponse from(Object body, HttpStatus status, Map<String, String> headers) {
        return CachedResponse.builder()
                .statusCode(status.value())
                .body(body)
                .headers(headers != null ? headers : new HashMap<>())
                .build();
    }
}