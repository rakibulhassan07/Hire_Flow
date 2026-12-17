package com.example.hireflow.service;

import com.example.hireflow.dto.notification.NotificationResponse;
import com.example.hireflow.dto.notification.UnreadCountResponse;
import com.example.hireflow.entity.Notification;
import com.example.hireflow.entity.User;
import com.example.hireflow.entity.type.EmailDeliveryStatus;
import com.example.hireflow.exception.ResourceNotFoundException;
import com.example.hireflow.repository.NotificationRepository;
import com.example.hireflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Transactional
public class NotificationService {

    private static final int MAX_PAGE_SIZE = 50;

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final AsyncNotificationEmailExecutor asyncEmailExecutor;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public NotificationResponse recordFromDomainEvent(NotificationDomainEvent event) {
        if (event.dedupKey() != null && notificationRepository.existsByDedupKey(event.dedupKey())) {
            return null;
        }

        User recipient = userRepository.findById(event.recipientUserId()).orElse(null);
        if (recipient == null) {
            return null;
        }

        Notification notification = Notification.builder()
                .recipientUser(recipient)
                .eventType(event.eventType())
                .title(truncate(event.title(), 200))
                .message(truncate(event.message(), 2000))
                .referenceType(event.referenceType())
                .referenceId(event.referenceId())
                .dedupKey(truncate(event.dedupKey(), 180))
                .isRead(false)
                .emailStatus(event.sendEmail() ? EmailDeliveryStatus.PENDING : EmailDeliveryStatus.NOT_REQUIRED)
                .build();

        Notification saved;
        try {
            saved = notificationRepository.saveAndFlush(notification);
        } catch (DataIntegrityViolationException ex) {
            // Concurrent duplicate dedupKey -> ignore cleanly without failing the caller
            return null;
        }

        if (event.sendEmail()) {
            asyncEmailExecutor.sendWithRetry(
                    saved.getId(),
                    recipient.getEmail(),
                    saved.getTitle(),
                    saved.getMessage()
            );
        }

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> listMyNotifications(Long userId, Boolean unreadOnly, Pageable pageable) {
        Pageable bounded = PageRequest.of(
                Math.max(pageable.getPageNumber(), 0),
                Math.min(Math.max(pageable.getPageSize(), 1), MAX_PAGE_SIZE)
        );
        Page<Notification> page = Boolean.TRUE.equals(unreadOnly)
                ? notificationRepository.findAllByRecipientUserIdAndIsReadOrderByCreatedAtDesc(userId, false, bounded)
                : notificationRepository.findAllByRecipientUserIdOrderByCreatedAtDesc(userId, bounded);
        return page.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public UnreadCountResponse getUnreadCount(Long userId) {
        return new UnreadCountResponse(notificationRepository.countByRecipientUserIdAndIsReadFalse(userId));
    }

    public NotificationResponse markAsRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findByIdAndRecipientUserId(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notification = notificationRepository.save(notification);
        }
        return toResponse(notification);
    }

    public int markAllAsRead(Long userId) {
        return notificationRepository.markAllAsRead(userId, Instant.now());
    }

    private NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(
                n.getId(),
                n.getEventType(),
                n.getTitle(),
                n.getMessage(),
                n.getReferenceType(),
                n.getReferenceId(),
                n.isRead(),
                n.getReadAt(),
                n.getEmailStatus(),
                n.getCreatedAt()
        );
    }

    private String truncate(String value, int maxLen) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }
}
