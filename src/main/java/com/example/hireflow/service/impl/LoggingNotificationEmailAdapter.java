package com.example.hireflow.service.impl;

import com.example.hireflow.service.NotificationEmailPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Safe default email delivery adapter when SMTP is not configured.
 * Logs event metadata only (no recipient PII or sensitive content).
 */
@Slf4j
@Component
public class LoggingNotificationEmailAdapter implements NotificationEmailPort {

    @Override
    public void sendEmail(String recipientEmail, String subject, String body) {
        log.info("Notification email dispatch simulated (subject='{}')", subject);
    }
}
