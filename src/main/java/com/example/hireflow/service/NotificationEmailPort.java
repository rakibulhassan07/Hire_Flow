package com.example.hireflow.service;

/**
 * Outbound email delivery boundary for notifications.
 * Implementations must never include private resume content or raw secrets.
 */
public interface NotificationEmailPort {

    void sendEmail(String recipientEmail, String subject, String body);
}
