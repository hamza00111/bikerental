package com.hsamid.bikerental.user.command.domain.repository;

import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class UserEmail {

    @EqualsAndHashCode.Include
    private final String email;

    private final String userId;

    private final LocalDateTime reservedAt;

    @Builder(toBuilder = true)
    public UserEmail(String email, String userId, LocalDateTime reservedAt) {
        this.email = email;
        this.userId = userId;
        this.reservedAt = reservedAt;
    }
}
