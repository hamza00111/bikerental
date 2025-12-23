package com.hsamid.bikerental.infrastructure.commandbus;

import com.hsamid.bikerental.common.domain.Command;

/**
 * Command Bus for dispatching commands to their handlers.
 * Provides a single entry point for all write operations.
 */
public interface CommandBus {

    /**
     * Dispatch a command to its registered handler.
     *
     * @param command The command to dispatch
     * @param <T> The command type
     */
    <T extends Command> void dispatch(T command);

    /**
     * Register a command handler for a specific command type.
     *
     * @param commandType The command class
     * @param handler The handler to invoke
     * @param <T> The command type
     */
    <T extends Command> void register(Class<T> commandType, CommandHandler<T> handler);
}
