package com.hsamid.bikerental.user.command.application;

import com.hsamid.bikerental.common.application.CommandHandler;
import com.hsamid.bikerental.common.domain.DomainEvent;
import com.hsamid.bikerental.common.domain.EventStore;
import com.hsamid.bikerental.common.messaging.EventBus;
import com.hsamid.bikerental.user.command.domain.User;
import com.hsamid.bikerental.user.command.domain.commands.EncodePassword;
import com.hsamid.bikerental.user.command.domain.commands.RegisterUserCommand;
import com.hsamid.bikerental.user.command.domain.exception.UserAlreadyExistsException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Slf4j
public class UserCommandHandler extends CommandHandler<String> {

    private final EncodePassword passwordEncoder;

    public UserCommandHandler(EventStore<String> eventStore, EventBus eventBus, EncodePassword passwordEncoder) {
        super(eventStore, eventBus);
        this.passwordEncoder = passwordEncoder;
    }

    public void handleRegisterUserCommand(RegisterUserCommand cmd) {
        log.info("Handling RegisterUserCommand for user: {}", cmd.userId());
        List<DomainEvent> existingEvents = eventStore.getEventsForAggregate(cmd.userId());
        if (!existingEvents.isEmpty()) {
            throw new UserAlreadyExistsException(cmd.userId());
        }

        // Encode password before passing to domain (domain receives hashed password)
        // Note: Domain validation of encoded password happens in User.register()
        String encodedPassword = passwordEncoder.encode(cmd.password());
        User user = User.register(cmd.userId(), cmd.firstName(), cmd.lastName(), cmd.email(), encodedPassword);

        persistAndPublishEvents(cmd.userId(), user, -1);
        log.info("Successfully registered user: {}", cmd.userId());
    }

}
