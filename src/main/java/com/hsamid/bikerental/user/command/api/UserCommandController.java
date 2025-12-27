package com.hsamid.bikerental.user.command.api;

import com.hsamid.bikerental.common.application.CommandBus;
import com.hsamid.bikerental.user.command.domain.commands.RegisterUserCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@Validated
@Slf4j
public class UserCommandController {

    private static final String MEDIA_TYPE_V1 = "application/vnd.bikerental.user-v1+json";

    private final CommandBus commandBus;

    public UserCommandController(@Qualifier("simpleUserCommandBus") CommandBus commandBus) {
        this.commandBus = commandBus;
    }

    @PostMapping(consumes = MEDIA_TYPE_V1, produces = MEDIA_TYPE_V1)
    public ResponseEntity<UserRegistrationResponse> registerUser(
            @RequestHeader(value = "X-Correlation-ID", required = false) String correlationId,
            @Valid @RequestBody RegisterUserRequest request
    ) {
        if (correlationId == null) {
            correlationId = UUID.randomUUID().toString();
        }

        RegisterUserCommand command = new RegisterUserCommand(
                request.userId(),
                request.firstName(),
                request.lastName(),
                request.email(),
                request.password(),
                correlationId,
                null
        );
        commandBus.dispatch(command);
        log.info("Successfully registered user with ID: {} [correlationId={}]", request.userId, correlationId);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new UserRegistrationResponse(request.userId,
                        "An email has been sent to " + request.email + " for verification."));
    }

    public record RegisterUserRequest(
            @NotBlank(message = "UserId should not be blank")
            String userId,

            @NotBlank(message = "First name should not be blank")
            String firstName,

            @NotBlank(message = "Last name should not be blank")
            String lastName,

            @NotBlank(message = "Email should not be blank")
            String email,

            @Size(min = 8, message = "Password should be at least 8 characters long")
            String password) {
    }

    public record UserRegistrationResponse(String userId, String message) {

    }
}
