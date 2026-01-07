package com.hsamid.bikerental.user.query.readmodel;

import com.hsamid.bikerental.common.valueobjects.user.UserRole;
import com.hsamid.bikerental.common.valueobjects.user.UserStatus;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

@Document(collection = "users")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserReadModel {

    @Id
    private String id;

    private String userId;

    private String firstName;

    private String lastName;

    @Indexed(unique = true)
    private String email;

    private UserStatus status;

    private String verificationToken;

    private LocalDateTime registeredAt;

    private LocalDateTime verificationTokenExpiresAt;

    private LocalDateTime verifiedAt;

    private List<UserRole> roles;

}
