package com.example.hireflow.service;

import com.example.hireflow.entity.type.EmailDeliveryStatus;
import com.example.hireflow.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AsyncNotificationEmailExecutor {

    private static final int MAX_ATTEMPTS = 3;

    private final NotificationEmailPort emailPort;
    private final NotificationRepository notificationRepository;

    @Async
    @Transactional
    public void sendWithRetry(Long notificationId, String recipientEmail, String subject, String body) {
        boolean delivered = false;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                emailPort.sendEmail(recipientEmail, subject, body);
                delivered = true;
                break;
            } catch (Exception ex) {
                log.warn("Email delivery attempt {}/{} failed for notificationId={}", attempt, MAX_ATTEMPTS, notificationId);
            }
        }

        EmailDeliveryStatus finalStatus = delivered ? EmailDeliveryStatus.SENT : EmailDeliveryStatus.FAILED;
        notificationRepository.findById(notificationId).ifPresent(notification -> {
            notification.setEmailStatus(finalStatus);
            notificationRepository.save(notification);
        });
    }
}
