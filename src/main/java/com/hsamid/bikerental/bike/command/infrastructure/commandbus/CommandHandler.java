package com.hsamid.bikerental.bike.command.infrastructure.commandbus;

import com.hsamid.bikerental.common.domain.Command;

/**
 * Functional interface for handling commands.
 * Command handlers contain business logic and interact with aggregates.
 */
@FunctionalInterface
public interface CommandHandler<T extends Command> {
    /**
     * Handle a command.
     *
     * @param command The command to handle
     */
    void handle(T command);
}
