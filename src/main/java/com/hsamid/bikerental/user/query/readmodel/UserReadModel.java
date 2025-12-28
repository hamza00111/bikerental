package com.hsamid.bikerental.user.query.readmodel;

import com.hsamid.bikerental.common.valueobjects.user.UserStatus;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "users")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserReadModel {

    @Id
    private String id;  // MongoDB's _id field

    private String userId;  // Keep as regular field for queries

    private String firstName;

    private String lastName;

    @Indexed(unique = true)
    private String email;

    private String password;

    private UserStatus status;

    private String verificationToken;

    private LocalDateTime verificationTokenExpiresAt;

    private LocalDateTime verifiedAt;

}
