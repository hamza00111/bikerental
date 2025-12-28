package com.hsamid.bikerental.user.command.application;

/**
 * Email service abstraction.
 * Allows different implementations for dev/prod environments.
 */
public interface EmailService {

    /**
     * Send verification email to user.
     *
     * @param userId User identifier
     * @param email Email address
     * @param firstName User's first name for personalization
     * @param verificationToken Verification token to include in link
     */
    void sendVerificationEmail(String userId, String email, String firstName, String verificationToken);

    /**
     * Send verification success notification.
     *
     * @param email Email address
     * @param firstName User's first name
     */
    void sendVerificationSuccessEmail(String email, String firstName);
}
