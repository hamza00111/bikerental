package com.hsamid.bikerental.common.alerting;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Logging-based implementation of AlertingService.
 * Logs alerts with structured format for easy parsing and monitoring.
 * Can be extended or replaced with real alerting integrations (Slack, Email, PagerDuty).
 */
@Service
public class LoggingAlertingService implements AlertingService {

    private static final Logger log = LoggerFactory.getLogger(LoggingAlertingService.class);
    private static final String ALERT_PREFIX = "[ALERT]";

    @Override
    public void sendAlert(String title, String message, AlertLevel level) {
        String formattedAlert = formatAlert(title, message, level);

        switch (level) {
            case INFO -> log.info(formattedAlert);
            case WARNING -> log.warn(formattedAlert);
            case CRITICAL -> log.error(formattedAlert);
        }
    }

    /**
     * Format alert message with structured information.
     *
     * @param title   Alert title
     * @param message Alert message
     * @param level   Alert level
     * @return Formatted alert string
     */
    private String formatAlert(String title, String message, AlertLevel level) {
        return String.format("%s [%s] %s - %s",
                ALERT_PREFIX,
                level,
                title,
                message);
    }
}
