package com.hsamid.bikerental.user.command.domain.events;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.hsamid.bikerental.common.valueobjects.user.UserRole;
import com.hsamid.bikerental.common.valueobjects.user.UserStatus;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;


@Getter
public final class UserRegisteredEvent extends UserEvent {

    private final String userId;
    private final String firstName;
    private final String lastName;
    private final String email;
    private final UserStatus status;
    private final LocalDateTime registeredAt;
    private final List<UserRole> roles;

    public UserRegisteredEvent(String userId,
                               String firstName,
                               String lastName,
                               String email,
                               UserStatus status,
                               LocalDateTime registeredAt,
                               List<UserRole> roles) {
        super(userId);
        this.userId = userId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.status = status;
        this.registeredAt = registeredAt;
        this.roles = roles;
    }

    @JsonCreator
    public UserRegisteredEvent(
            @JsonProperty("eventId")  String eventId,
            @JsonProperty("userId") String userId,
            @JsonProperty("firstName") String firstName,
            @JsonProperty("lastName") String lastName,
            @JsonProperty("email") String email,
            @JsonProperty("status") UserStatus status,
            @JsonProperty("occurredOn") LocalDateTime occurredOn,
            @JsonProperty("eventVersion") int eventVersion,
            @JsonProperty("correlationId") String correlationId,
            @JsonProperty("causationId") String causationId,
            @JsonProperty("registeredAt") LocalDateTime registeredAt,
            @JsonProperty("roles") List<UserRole> roles
    ) {
        super(eventId, userId, occurredOn, eventVersion, correlationId, causationId);
        this.userId = userId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.status = status;
        this.registeredAt = registeredAt;
        this.roles = roles;
    }

}
