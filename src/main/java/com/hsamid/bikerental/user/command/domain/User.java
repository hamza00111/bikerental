package com.hsamid.bikerental.user.command.domain;

import com.hsamid.bikerental.common.domain.AggregateRoot;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.valueobjects.user.UserStatus;
import com.hsamid.bikerental.user.command.domain.events.UserEvent;
import com.hsamid.bikerental.user.command.domain.events.UserRegisteredEvent;
import com.hsamid.bikerental.user.command.domain.exception.InvalidUserStateException;
import lombok.Getter;

@Getter
public class User extends AggregateRoot {

    private final String userId;
    private String firstName;
    private String lastName;
    private String email;
    private UserStatus status;

    /**
     * Protected constructor for subclasses.
     * Aggregates should use static factory methods, not public constructors.
     *
     * @param userId The unique identifier for the user aggregate
     */
    private User(String userId) {
        super(userId);
        this.userId = userId;
    }

    public static User register(String userId, String firstName, String lastName, String email, String password) {
        if (userId == null || userId.isBlank()) {
            throw new InvalidUserStateException("User ID cannot be empty");
        }

        if (firstName == null || firstName.isBlank()) {
            throw new InvalidUserStateException("First name cannot be empty");
        }

        if (lastName == null || lastName.isBlank()) {
            throw new InvalidUserStateException("Last name cannot be empty");
        }

        if (email == null || email.isBlank()) {
            throw new InvalidUserStateException("Email cannot be empty");
        }

        if (password == null || password.isBlank()) {
            throw new InvalidUserStateException("Password cannot be empty");
        }

        User user = new User(userId);
        user.applyEvent(new UserRegisteredEvent(userId, firstName, lastName, email, password, UserStatus.NOT_VERIFIED));

        return user;
    }

    @Override
    protected void apply(DomainEvent event) {
        if (!(event instanceof UserEvent userEvent)) {
            throw new IllegalArgumentException(
                    "User aggregate can only apply UserEvent, received: " +
                            event.getClass().getName()
            );
        }

        switch (userEvent) {
            case UserRegisteredEvent e -> apply(e);
        }
    }

    private void apply(UserRegisteredEvent event) {
        this.firstName = event.getFirstName();
        this.lastName = event.getLastName();
        this.email = event.getEmail();
        this.status = event.getStatus();
    }
}
