package com.hsamid.bikerental.user.command.domain.events;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.hsamid.bikerental.common.valueobjects.user.UserStatus;
import lombok.Getter;

import java.time.LocalDateTime;


@Getter
public final class UserRegisteredEvent extends UserEvent {

    private final String userId;
    private final String firstName;
    private final String lastName;
    private final String email;
    private final String password;
    private final UserStatus status;

    public UserRegisteredEvent(String userId, String firstName, String lastName, String email, String password,
                               UserStatus status) {
        super(userId);
        this.userId = userId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.password = password;
        this.status = status;
    }

    @JsonCreator
    public UserRegisteredEvent(
            @JsonProperty("eventId")  String eventId,
            @JsonProperty("userId") String userId,
            @JsonProperty("firstName") String firstName,
            @JsonProperty("lastName") String lastName,
            @JsonProperty("email") String email,
            @JsonProperty("password") String password,
            @JsonProperty("status") UserStatus status,
            @JsonProperty("occurredOn") LocalDateTime occurredOn,
            @JsonProperty("eventVersion") int eventVersion,
            @JsonProperty("correlationId") String correlationId,
            @JsonProperty("causationId") String causationId
    ) {
        super(eventId, userId, occurredOn, eventVersion, correlationId, causationId);
        this.userId = userId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.password = password;
        this.status = status;
    }

}
