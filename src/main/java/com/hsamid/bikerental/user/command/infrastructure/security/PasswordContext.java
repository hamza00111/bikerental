package com.hsamid.bikerental.user.command.infrastructure.security;

/**
 * Thread-local context for passing plain-text passwords
 * from command handlers to credential projections.
 * This ensures passwords never appear in domain events.
 * CRITICAL: Always call clear() in a finally block to prevent memory leaks.
 */
public class PasswordContext {

    private static final ThreadLocal<String> plainPassword = new ThreadLocal<>();

    /**
     * Set the plain-text password for the current thread.
     * Should be called by command handlers before dispatching events.
     *
     * @param password the plain-text password
     */
    public static void setPlainPassword(String password) {
        plainPassword.set(password);
    }

    /**
     * Get the plain-text password for the current thread.
     * Should be called by credential projections to hash and store.
     *
     * @return the plain-text password, or null if not set
     */
    public static String getPlainPassword() {
        return plainPassword.get();
    }

    /**
     * Clear the password from the current thread.
     * MUST be called in a finally block to prevent memory leaks.
     */
    public static void clear() {
        plainPassword.remove();
    }
}
