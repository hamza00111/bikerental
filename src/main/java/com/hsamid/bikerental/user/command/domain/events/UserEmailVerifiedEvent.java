package com.hsamid.bikerental.user.command.domain.events;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * Event fired when user successfully verifies their email.
 */
@Getter
public final class UserEmailVerifiedEvent extends UserEvent {

    private final String userId;
    private final LocalDateTime verifiedAt;

    public UserEmailVerifiedEvent(String userId, LocalDateTime verifiedAt) {
        super(userId);
        this.userId = userId;
        this.verifiedAt = verifiedAt;
    }

    @JsonCreator
    public UserEmailVerifiedEvent(
            @JsonProperty("eventId") String eventId,
            @JsonProperty("userId") String userId,
            @JsonProperty("verifiedAt") LocalDateTime verifiedAt,
            @JsonProperty("occurredOn") LocalDateTime occurredOn,
            @JsonProperty("eventVersion") int eventVersion,
            @JsonProperty("correlationId") String correlationId,
            @JsonProperty("causationId") String causationId
    ) {
        super(eventId, userId, occurredOn, eventVersion, correlationId, causationId);
        this.userId = userId;
        this.verifiedAt = verifiedAt;
    }
}
