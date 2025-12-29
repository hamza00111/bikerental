package com.hsamid.bikerental.user.query.projection;

import com.hsamid.bikerental.common.messaging.EventHandler;
import com.hsamid.bikerental.user.command.domain.commands.EncodePassword;
import com.hsamid.bikerental.user.command.domain.events.UserEvent;
import com.hsamid.bikerental.user.command.domain.events.UserRegisteredEvent;
import com.hsamid.bikerental.user.command.infrastructure.security.PasswordContext;
import com.hsamid.bikerental.user.query.readmodel.UserCredential;
import com.hsamid.bikerental.user.query.repository.UserCredentialRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Projection that handles user credential storage separately from events.
 */
@Component
@Slf4j
public class UserCredentialProjection implements EventHandler<UserEvent> {

    private final UserCredentialRepository credentialRepository;
    private final EncodePassword passwordEncoder;

    public UserCredentialProjection(
            UserCredentialRepository credentialRepository,
            EncodePassword passwordEncoder) {
        this.credentialRepository = credentialRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void handle(UserEvent event) {
        if (event instanceof UserRegisteredEvent) {
            onUserRegistered((UserRegisteredEvent) event);
        }
        // Future: Handle PasswordChangedEvent here
    }

    /**
     * Create credential when user is registered.
     * Password is retrieved from thread-local context, hashed, and stored separately.
     */
    private void onUserRegistered(UserRegisteredEvent event) {
        log.info("Creating credentials for user: {}", event.getUserId());

        // Get plain password from thread-local context
        String plainPassword = PasswordContext.getPlainPassword();
        if (plainPassword == null) {
            throw new IllegalStateException("Password context not set for user registration: " + event.getUserId());
        }

        // Hash the password
        String passwordHash = passwordEncoder.encode(plainPassword);

        // Store in separate credential document
        UserCredential credential = UserCredential.builder()
                .userId(event.getUserId())
                .passwordHash(passwordHash)
                .createdAt(LocalDateTime.now())
                .lastPasswordChange(LocalDateTime.now())
                .build();

        credentialRepository.save(credential);

        log.info("Credentials created for user: {}", event.getUserId());
    }
}
