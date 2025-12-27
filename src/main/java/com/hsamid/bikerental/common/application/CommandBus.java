package com.hsamid.bikerental.common.application;

import com.hsamid.bikerental.common.domain.Command;
import com.hsamid.bikerental.common.messaging.EventContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Command Bus for dispatching commands to their handlers.
 * Provides a single entry point for all write operations.
 * This is an application service interface (port in hexagonal architecture).
 * Implementations are in the infrastructure layer (adapters).
 */
public interface CommandBus {

    Logger log = LoggerFactory.getLogger(CommandBus.class);

    /**
     * Dispatch a command to its registered handler.
     *
     * @param command The command to dispatch
     * @param <T> The command type
     */
    <T extends Command> void dispatch(T command);

    default <T extends Command> void validateAndEnrichEventContextWithTracingContext(T command) {
        String correlationId = command.getCorrelationId();
        if (correlationId == null) {
            throw new IllegalArgumentException(
                    "Command must have a correlationId. " +
                            "REST controllers should extract from X-Correlation-ID header or generate. " +
                            "Event handlers should use the causing event's correlationId."
            );
        }
        command.validate();
        EventContext.setCorrelationId(correlationId);

        String causationId = command.getCausationId();
        EventContext.setCausationId(causationId);  // null is okay

        log.info("Dispatching command: {} [correlationId={}, causationId={}]",
                command.getClass().getSimpleName(),
                correlationId,
                causationId != null ? causationId : "none");
    }

}
