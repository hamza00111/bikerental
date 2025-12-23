package com.hsamid.bikerental.infrastructure.commandbus;

import com.hsamid.bikerental.common.domain.Command;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple implementation of CommandBus using a registry pattern.
 * Routes commands to their handlers based on command type.
 */
@Component
public class SimpleCommandBus implements CommandBus {
    private static final Logger log = LoggerFactory.getLogger(SimpleCommandBus.class);

    private final Map<Class<?>, CommandHandler<?>> handlers = new ConcurrentHashMap<>();

    @Override
    @SuppressWarnings("unchecked")
    @Transactional
    public <T extends Command> void dispatch(T command) {
        Class<?> commandType = command.getClass();
        CommandHandler<T> handler = (CommandHandler<T>) handlers.get(commandType);

        if (handler == null) {
            throw new UnsupportedOperationException(
                "No handler registered for command: " + commandType.getName()
            );
        }

        log.info("Dispatching command: {}", commandType.getSimpleName());

        try {
            handler.handle(command);
            log.info("Successfully handled command: {}", commandType.getSimpleName());
        } catch (Exception e) {
            log.error("Error handling command: {}", commandType.getSimpleName(), e);
            throw new CommandHandlingException("Failed to handle command: " + commandType.getSimpleName(), e);
        }
    }

    @Override
    public <T extends Command> void register(Class<T> commandType, CommandHandler<T> handler) {
        if (handlers.containsKey(commandType)) {
            throw new IllegalStateException(
                "Handler already registered for command: " + commandType.getName()
            );
        }

        handlers.put(commandType, handler);
        log.info("Registered handler for command: {}", commandType.getSimpleName());
    }
}
