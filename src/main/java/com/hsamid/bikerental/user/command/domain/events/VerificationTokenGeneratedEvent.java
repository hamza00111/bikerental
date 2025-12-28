package com.hsamid.bikerental.user.command.domain.events;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * Event fired when a new verification token is generated.
 * This happens during registration or when requesting a new token.
 */
@Getter
public final class VerificationTokenGeneratedEvent extends UserEvent {

    private final String userId;
    private final String token;
    private final LocalDateTime expiresAt;

    public VerificationTokenGeneratedEvent(String userId, String token, LocalDateTime expiresAt) {
        super(userId);
        this.userId = userId;
        this.token = token;
        this.expiresAt = expiresAt;
    }

    @JsonCreator
    public VerificationTokenGeneratedEvent(
            @JsonProperty("eventId") String eventId,
            @JsonProperty("userId") String userId,
            @JsonProperty("token") String token,
            @JsonProperty("expiresAt") LocalDateTime expiresAt,
            @JsonProperty("occurredOn") LocalDateTime occurredOn,
            @JsonProperty("eventVersion") int eventVersion,
            @JsonProperty("correlationId") String correlationId,
            @JsonProperty("causationId") String causationId
    ) {
        super(eventId, userId, occurredOn, eventVersion, correlationId, causationId);
        this.userId = userId;
        this.token = token;
        this.expiresAt = expiresAt;
    }
}
