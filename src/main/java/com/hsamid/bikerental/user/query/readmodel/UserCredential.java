package com.hsamid.bikerental.user.query.readmodel;

import lombok.Builder;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/**
 * Separate credential storage for user passwords.
 */
@Document(collection = "user_credentials")
@Data
@Builder
public class UserCredential {

    @Id
    private String userId;

    /**
     * BCrypt-hashed password.
     */
    private String passwordHash;

    /**
     * When the credential was created.
     */
    private LocalDateTime createdAt;

    /**
     * When the password was last changed.
     */
    private LocalDateTime lastPasswordChange;

    /**
     * Version for optimistic locking.
     */
    @Version
    private Long version;
}
