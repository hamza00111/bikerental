package com.hsamid.bikerental.infrastructure.commandbus;

/**
 * Exception thrown when command handling fails.
 */
public class CommandHandlingException extends RuntimeException {
    public CommandHandlingException(String message, Throwable cause) {
        super(message, cause);
    }
}
