package com.example.hireflow.service;

import com.example.hireflow.entity.Notification;
import com.example.hireflow.entity.type.EmailDeliveryStatus;
import com.example.hireflow.repository.NotificationRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class AsyncNotificationEmailExecutorTest {

    @Test
    void retriesTransientFailuresAndMarksSentOnSuccess() {
        NotificationRepository repo = mock(NotificationRepository.class);
        NotificationEmailPort emailPort = mock(NotificationEmailPort.class);

        Notification notification = Notification.builder()
                .id(10L)
                .emailStatus(EmailDeliveryStatus.PENDING)
                .build();
        when(repo.findById(10L)).thenReturn(Optional.of(notification));

        doThrow(new RuntimeException("SMTP timeout 1"))
                .doThrow(new RuntimeException("SMTP timeout 2"))
                .doNothing()
                .when(emailPort).sendEmail("user@example.com", "Subject", "Body");

        AsyncNotificationEmailExecutor executor = new AsyncNotificationEmailExecutor(emailPort, repo);
        executor.sendWithRetry(10L, "user@example.com", "Subject", "Body");

        verify(emailPort, times(3)).sendEmail("user@example.com", "Subject", "Body");
        assertEquals(EmailDeliveryStatus.SENT, notification.getEmailStatus());
        verify(repo).save(notification);
    }

    @Test
    void marksFailedAfterMaxRetryAttemptsExhausted() {
        NotificationRepository repo = mock(NotificationRepository.class);
        NotificationEmailPort emailPort = mock(NotificationEmailPort.class);

        Notification notification = Notification.builder()
                .id(11L)
                .emailStatus(EmailDeliveryStatus.PENDING)
                .build();
        when(repo.findById(11L)).thenReturn(Optional.of(notification));

        doThrow(new RuntimeException("Permanent failure"))
                .when(emailPort).sendEmail(anyString(), anyString(), anyString());

        AsyncNotificationEmailExecutor executor = new AsyncNotificationEmailExecutor(emailPort, repo);
        executor.sendWithRetry(11L, "user@example.com", "Subject", "Body");

        verify(emailPort, times(3)).sendEmail("user@example.com", "Subject", "Body");
        assertEquals(EmailDeliveryStatus.FAILED, notification.getEmailStatus());
        verify(repo).save(notification);
    }
}
