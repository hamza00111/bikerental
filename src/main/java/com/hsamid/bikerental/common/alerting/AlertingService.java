package com.hsamid.bikerental.common.alerting;

/**
 * Service for sending alerts about system events and failures.
 * Initial implementation uses logging, but can be extended to support
 * Slack, Email, PagerDuty, or other notification channels.
 */
public interface AlertingService {

    /**
     * Send an alert with specified severity level.
     *
     * @param title   Short title/subject of the alert
     * @param message Detailed alert message
     * @param level   Severity level (INFO, WARNING, CRITICAL)
     */
    void sendAlert(String title, String message, AlertLevel level);

    /**
     * Send an informational alert.
     *
     * @param title   Short title of the alert
     * @param message Detailed message
     */
    default void sendInfo(String title, String message) {
        sendAlert(title, message, AlertLevel.INFO);
    }

    /**
     * Send a warning alert.
     *
     * @param title   Short title of the alert
     * @param message Detailed message
     */
    default void sendWarning(String title, String message) {
        sendAlert(title, message, AlertLevel.WARNING);
    }

    /**
     * Send a critical alert.
     *
     * @param title   Short title of the alert
     * @param message Detailed message
     */
    default void sendCritical(String title, String message) {
        sendAlert(title, message, AlertLevel.CRITICAL);
    }
}
