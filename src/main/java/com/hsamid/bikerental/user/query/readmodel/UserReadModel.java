package com.hsamid.bikerental.user.query.readmodel;

import com.hsamid.bikerental.common.valueobjects.user.UserStatus;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "users")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserReadModel {

    @Id
    private String userId;

    private String firstName;

    private String lastName;

    private String email;

    private String password;

    private UserStatus status;

}
