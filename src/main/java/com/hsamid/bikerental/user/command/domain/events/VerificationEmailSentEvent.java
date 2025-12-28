package com.hsamid.bikerental.user.command.domain.events;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * Event fired when verification email is sent (for auditing/retry).
 * Note: This is optional - could be handled by external email service
 */
@Getter
public final class VerificationEmailSentEvent extends UserEvent {

    private final String userId;
    private final String email;
    private final LocalDateTime sentAt;

    public VerificationEmailSentEvent(String userId, String email, LocalDateTime sentAt) {
        super(userId);
        this.userId = userId;
        this.email = email;
        this.sentAt = sentAt;
    }

    @JsonCreator
    public VerificationEmailSentEvent(
            @JsonProperty("eventId") String eventId,
            @JsonProperty("userId") String userId,
            @JsonProperty("email") String email,
            @JsonProperty("sentAt") LocalDateTime sentAt,
            @JsonProperty("occurredOn") LocalDateTime occurredOn,
            @JsonProperty("eventVersion") int eventVersion,
            @JsonProperty("correlationId") String correlationId,
            @JsonProperty("causationId") String causationId
    ) {
        super(eventId, userId, occurredOn, eventVersion, correlationId, causationId);
        this.userId = userId;
        this.email = email;
        this.sentAt = sentAt;
    }
}
