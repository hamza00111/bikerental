package com.hsamid.bikerental.user.command.infrastructure.email;

import com.hsamid.bikerental.user.command.application.EmailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/**
 * Test email service that logs emails to console instead of sending.
 * Active when 'test' profile is enabled.
 */
@Service
@Profile("test")
@Slf4j
public class ConsoleEmailService implements EmailService {

    @Value("${bikerental.app.base-url:http://localhost:8080}")
    private String baseUrl;

    @Override
    public void sendVerificationEmail(String userId, String email, String firstName, String verificationToken) {
        String verificationUrl = String.format(
            "%s/api/auth/verify-email?userId=%s&token=%s",
            baseUrl, userId, verificationToken
        );

        log.info("""

            ========================================
            EMAIL: Verification Email
            ========================================
            To: {}
            Subject: Verify Your Email - Bike Rental

            Hi {},

            Thank you for registering with Bike Rental!

            Please verify your email address by clicking the link below:
            {}

            This link will expire in 24 hours.

            If you didn't create this account, please ignore this email.

            Best regards,
            Bike Rental Team
            ========================================

            """, email, firstName, verificationUrl);
    }

    @Override
    public void sendVerificationSuccessEmail(String email, String firstName) {
        log.info("""

            ========================================
            EMAIL: Verification Success
            ========================================
            To: {}
            Subject: Email Verified - Bike Rental

            Hi {},

            Your email has been successfully verified!

            You can now start renting bikes.

            Best regards,
            Bike Rental Team
            ========================================

            """, email, firstName);
    }
}
