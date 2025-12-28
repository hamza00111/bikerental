package com.hsamid.bikerental.user.command.infrastructure.email;

import com.hsamid.bikerental.user.command.application.EmailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * SMTP email service for dev and production environments.
 * Not active in test profile (uses ConsoleEmailService instead).
 */
@Service
@Profile("!test")
@Slf4j
public class SmtpEmailService implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${bikerental.app.base-url}")
    private String baseUrl;

    @Value("${spring.mail.from:noreply@bikerental.com}")
    private String fromEmail;

    public SmtpEmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void sendVerificationEmail(String userId, String email, String firstName, String verificationToken) {
        String emailBody = generateVerificationEmailBody(userId, firstName, verificationToken);

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(email);
            message.setSubject("Verify Your Email - Bike Rental");
            message.setText(emailBody);

            mailSender.send(message);
            log.info("Verification email sent successfully to: {}", email);
        } catch (Exception e) {
            log.error("Failed to send verification email to: {}", email, e);
            throw new EmailSendException("Failed to send verification email", e);
        }
    }

    private String generateVerificationEmailBody(String userId, String firstName, String verificationToken) {
        String verificationUrl = String.format(
            "%s/api/auth/verify-email?userId=%s&token=%s",
            baseUrl, userId, verificationToken
        );

        return String.format("""
            Hi %s,

            Thank you for registering with Bike Rental!

            Please verify your email address by clicking the link below:
            %s

            This link will expire in 24 hours.

            If you didn't create this account, please ignore this email.

            Best regards,
            Bike Rental Team
            """, firstName, verificationUrl);
    }

    @Override
    public void sendVerificationSuccessEmail(String email, String firstName) {
        String emailBody = String.format("""
            Hi %s,

            Your email has been successfully verified!

            You can now start renting bikes.

            Best regards,
            Bike Rental Team
            """, firstName);

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(email);
            message.setSubject("Email Verified - Bike Rental");
            message.setText(emailBody);

            mailSender.send(message);
            log.info("Verification success email sent to: {}", email);
        } catch (Exception e) {
            log.error("Failed to send verification success email to: {}", email, e);
            // Don't throw - this is not critical
        }
    }

    public static class EmailSendException extends RuntimeException {
        public EmailSendException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
