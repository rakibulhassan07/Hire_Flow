package com.example.hireflow.service;

import com.example.hireflow.dto.admin.AuditLogCleanupResponse;
import com.example.hireflow.dto.admin.AuditLogResponse;
import com.example.hireflow.entity.AuditLog;
import com.example.hireflow.entity.User;
import com.example.hireflow.exception.ResourceNotFoundException;
import com.example.hireflow.repository.AuditLogRepository;
import com.example.hireflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class AuditLogService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 50;

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    @Value("${app.audit.retention-days:10}")
    private int retentionDays = 10;

    public void record(
            Long actorUserId,
            String action,
            String targetType,
            Long targetId,
            Map<String, Object> metadata,
            String ipAddress
    ) {
        User actor = userRepository.findById(actorUserId).orElse(null);
        if (actor == null) {
            return;
        }
        String metadataJson = null;
        if (metadata != null && !metadata.isEmpty()) {
            try {
                metadataJson = objectMapper.writeValueAsString(metadata);
            } catch (Exception ignored) {
                metadataJson = null;
            }
        }

        AuditLog logEntry = AuditLog.builder()
                .actorUser(actor)
                .actorRole(actor.getRole())
                .action(action)
                .targetType(targetType)
                .targetId(targetId)
                .metadataJson(metadataJson)
                .ipAddress(ipAddress)
                .build();
        auditLogRepository.save(logEntry);
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> listAuditLogs(String targetType, Long targetId, Pageable pageable) {
        int size = pageable.getPageSize() > 0
                ? Math.min(pageable.getPageSize(), MAX_PAGE_SIZE)
                : DEFAULT_PAGE_SIZE;
        Pageable bounded = PageRequest.of(Math.max(pageable.getPageNumber(), 0), size);

        Page<AuditLog> page;
        if (targetType != null && !targetType.isBlank() && targetId != null) {
            page = auditLogRepository.findAllByTargetTypeAndTargetIdOrderByCreatedAtDescIdDesc(
                    targetType.trim().toUpperCase(),
                    targetId,
                    bounded
            );
        } else if (targetType != null && !targetType.isBlank()) {
            page = auditLogRepository.findAllByTargetTypeOrderByCreatedAtDescIdDesc(
                    targetType.trim().toUpperCase(),
                    bounded
            );
        } else {
            page = auditLogRepository.findAllByOrderByCreatedAtDescIdDesc(bounded);
        }
        return page.map(this::toResponse);
    }

    public void deleteAuditLog(Long logId) {
        if (!auditLogRepository.existsById(logId)) {
            throw new ResourceNotFoundException("Audit log not found");
        }
        auditLogRepository.deleteById(logId);
    }

    public AuditLogCleanupResponse cleanupAuditLogs(Integer olderThanDays, Integer keepLatest) {
        long deleted = 0;

        if (olderThanDays != null && olderThanDays > 0) {
            Instant cutoff = Instant.now().minus(olderThanDays, ChronoUnit.DAYS);
            deleted += auditLogRepository.deleteByCreatedAtBefore(cutoff);
        }

        if (keepLatest != null && keepLatest >= 0) {
            if (keepLatest == 0) {
                long total = auditLogRepository.count();
                auditLogRepository.deleteAllInBatch();
                deleted += total;
            } else {
                List<Long> keepIds = auditLogRepository.findLatestIds(PageRequest.of(0, keepLatest));
                if (!keepIds.isEmpty()) {
                    deleted += auditLogRepository.deleteAllByIdNotIn(keepIds);
                }
            }
        }

        return new AuditLogCleanupResponse(
                deleted,
                "Deleted " + deleted + " audit log entries."
        );
    }

    @Scheduled(cron = "${app.audit.cleanup-cron:0 0 2 * * *}")
    public void purgeExpiredAuditLogs() {
        int days = Math.max(retentionDays, 1);
        Instant cutoff = Instant.now().minus(days, ChronoUnit.DAYS);
        long deleted = auditLogRepository.deleteByCreatedAtBefore(cutoff);
        if (deleted > 0) {
            log.info("Purged {} audit log entries older than {} days", deleted, days);
        }
    }

    private AuditLogResponse toResponse(AuditLog logEntry) {
        return new AuditLogResponse(
                logEntry.getId(),
                logEntry.getActorUser().getId(),
                logEntry.getActorUser().getEmail(),
                logEntry.getActorRole(),
                logEntry.getAction(),
                logEntry.getTargetType(),
                logEntry.getTargetId(),
                logEntry.getMetadataJson(),
                logEntry.getIpAddress(),
                logEntry.getCreatedAt()
        );
    }
}
