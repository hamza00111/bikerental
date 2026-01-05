package com.hsamid.bikerental.common.application;

import com.hsamid.bikerental.common.domain.Command;
import com.hsamid.bikerental.common.logging.MessageLogger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Interceptor for logging command lifecycle and performance metrics.
 * </pre>
 */
@Component
@Slf4j
public class LoggingCommandInterceptor {

    /**
     * Log when a command is received (before handling).
     * This is the entry point of command processing.
     *
     * @param command The command being received
     */
    public void onCommandReceived(Command command) {
        MessageLogger.logCommandReceived(command);
    }

    /**
     * Log successful command handling with execution time.
     * Provides performance metrics for monitoring.
     *
     * @param command         The command that was successfully handled
     * @param executionTimeMs Execution time in milliseconds
     */
    public void onCommandHandled(Command command, long executionTimeMs) {
        MessageLogger.logCommandSuccess(command, executionTimeMs);

        if (executionTimeMs > 5000) {
            log.warn("Slow command execution detected: {} took {}ms [aggregateId={}]",
                    command.getClass().getSimpleName(),
                    executionTimeMs,
                    command.getAggregateId());
        }
    }

    /**
     * Log failed command handling with full error context.
     * Provides detailed information for debugging failures.
     *
     * @param command         The command that failed
     * @param exception       The exception that occurred during handling
     * @param executionTimeMs Execution time before failure (milliseconds)
     */
    public void onCommandFailed(Command command, Exception exception, long executionTimeMs) {
        MessageLogger.logCommandFailure(command, exception, executionTimeMs);
    }
}
