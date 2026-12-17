package com.example.hireflow.dto.notification;

import com.example.hireflow.entity.type.EmailDeliveryStatus;
import com.example.hireflow.entity.type.NotificationEventType;

import java.time.Instant;

public record NotificationResponse(
        Long id,
        NotificationEventType eventType,
        String title,
        String message,
        String referenceType,
        Long referenceId,
        boolean read,
        Instant readAt,
        EmailDeliveryStatus emailStatus,
        Instant createdAt
) {
}
