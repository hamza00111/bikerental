package com.hsamid.bikerental.user.command.infrastructure.repository;

import com.hsamid.bikerental.user.command.domain.repository.UserEmail;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.ZoneOffset;

@Entity
@Table(name = "user_emails")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class UserEmailEntity {

    @Id
    @Column(name = "email", nullable = false)
    private String email;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "reserved_at", nullable = false)
    private Instant reservedAt;

    public static UserEmailEntity toEntity(UserEmail userEmail) {
        return new UserEmailEntity(userEmail.getEmail(),
                userEmail.getUserId(),
                userEmail.getReservedAt().toInstant(ZoneOffset.UTC));
    }

}
