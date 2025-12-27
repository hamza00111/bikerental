package com.hsamid.bikerental.user.query.projection;

import com.hsamid.bikerental.common.messaging.EventHandler;
import com.hsamid.bikerental.user.command.domain.events.UserEvent;
import com.hsamid.bikerental.user.command.domain.events.UserRegisteredEvent;
import com.hsamid.bikerental.user.query.readmodel.UserReadModel;
import com.hsamid.bikerental.user.query.repository.UserReadRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class UserProjection implements EventHandler<UserEvent> {

    private final UserReadRepository readRepository;

    public UserProjection(UserReadRepository userReadRepository) {
        this.readRepository = userReadRepository;
    }

    @Override
    public void handle(UserEvent event) {
        switch (event) {
            case UserRegisteredEvent e -> on(e);
        }
    }

    private void on(UserRegisteredEvent event) {
        log.info("Projecting UserRegisteredEvent for user: {}", event.getUserId());

        UserReadModel readModel = UserReadModel.builder()
                .userId(event.getUserId())
                .firstName(event.getFirstName())
                .lastName(event.getLastName())
                .email(event.getEmail())
                .password(event.getPassword())
                .status(event.getStatus())
                .build();

        readRepository.save(readModel);

        log.info("Successfully created read model for user: {}", event.getUserId());
    }
}
