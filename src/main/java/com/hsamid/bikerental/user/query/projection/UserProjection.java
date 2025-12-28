package com.hsamid.bikerental.user.query.projection;

import com.hsamid.bikerental.common.messaging.EventHandler;
import com.hsamid.bikerental.common.valueobjects.user.UserStatus;
import com.hsamid.bikerental.user.command.domain.events.*;
import com.hsamid.bikerental.user.query.readmodel.UserReadModel;
import com.hsamid.bikerental.user.query.repository.UserReadRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@Slf4j
public class UserProjection implements EventHandler<UserEvent> {

    private final UserReadRepository readRepository;

    public UserProjection(UserReadRepository userReadRepository) {
        this.readRepository = userReadRepository;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handle(UserEvent event) {
        switch (event) {
            case UserRegisteredEvent e -> on(e);
            case VerificationTokenGeneratedEvent e -> on(e);
            case UserEmailVerifiedEvent e -> on(e);
            case VerificationEmailSentEvent e -> on(e);
        }
    }

    private void on(UserRegisteredEvent event) {
        log.info("Projecting UserRegisteredEvent for user: {}", event.getUserId());

        UserReadModel readModel = UserReadModel.builder()
                .id(event.getUserId())  // MongoDB's _id field
                .userId(event.getUserId())  // Regular field for queries
                .firstName(event.getFirstName())
                .lastName(event.getLastName())
                .email(event.getEmail())
                .password(event.getPassword())
                .status(event.getStatus())
                .build();

        readRepository.save(readModel);

        log.info("Successfully created read model for user: {}", event.getUserId());
    }

    private void on(VerificationTokenGeneratedEvent event) {
        log.info("Projecting VerificationTokenGeneratedEvent for user: {}", event.getUserId());

        UserReadModel readModel = readRepository.findById(event.getUserId())
                .orElseThrow(() -> new IllegalStateException(
                    "User read model not found: " + event.getUserId()
                ));

        readModel.setVerificationToken(event.getToken());
        readModel.setVerificationTokenExpiresAt(event.getExpiresAt());

        readRepository.save(readModel);

        log.info("Updated verification token for user: {}", event.getUserId());
    }

    private void on(UserEmailVerifiedEvent event) {
        log.info("Projecting UserEmailVerifiedEvent for user: {}", event.getUserId());

        UserReadModel readModel = readRepository.findById(event.getUserId())
                .orElseThrow(() -> new IllegalStateException(
                    "User read model not found: " + event.getUserId()
                ));

        readModel.setStatus(UserStatus.VERIFIED);
        readModel.setVerificationToken(null);  // Clear token
        readModel.setVerificationTokenExpiresAt(null);
        readModel.setVerifiedAt(event.getVerifiedAt());

        readRepository.save(readModel);

        log.info("Marked user as verified: {}", event.getUserId());
    }

    private void on(VerificationEmailSentEvent event) {
        log.debug("Verification email sent for user: {}", event.getUserId());
    }
}
