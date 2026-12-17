package com.example.hireflow.service;

import com.example.hireflow.entity.type.NotificationEventType;

/**
 * Domain event published inside business transactions and materialized into
 * persisted notifications + optional async email after transaction commit.
 */
public record NotificationDomainEvent(
        Long recipientUserId,
        NotificationEventType eventType,
        String title,
        String message,
        String referenceType,
        Long referenceId,
        String dedupKey,
        boolean sendEmail
) {
}
