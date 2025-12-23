package com.hsamid.bikerental.bike.command.application;

import com.hsamid.bikerental.common.domain.Command;

/**
 * Command Bus for dispatching commands to their handlers.
 * Provides a single entry point for all write operations.
 *
 * This is an application service interface (port in hexagonal architecture).
 * Implementations are in the infrastructure layer (adapters).
 */
public interface CommandBus {

    /**
     * Dispatch a command to its registered handler.
     *
     * @param command The command to dispatch
     * @param <T> The command type
     */
    <T extends Command> void dispatch(T command);

}
