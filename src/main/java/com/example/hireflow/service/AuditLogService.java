package com.example.hireflow.service;

import com.example.hireflow.dto.admin.AuditLogResponse;
import com.example.hireflow.entity.AuditLog;
import com.example.hireflow.entity.User;
import com.example.hireflow.repository.AuditLogRepository;
import com.example.hireflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class AuditLogService {

    private static final int MAX_PAGE_SIZE = 50;

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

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
        Pageable bounded = PageRequest.of(
                Math.max(pageable.getPageNumber(), 0),
                Math.min(Math.max(pageable.getPageSize(), 1), MAX_PAGE_SIZE)
        );
        Page<AuditLog> page;
        if (targetType != null && !targetType.isBlank() && targetId != null) {
            page = auditLogRepository.findAllByTargetTypeAndTargetIdOrderByCreatedAtDesc(
                    targetType.trim().toUpperCase(),
                    targetId,
                    bounded
            );
        } else if (targetType != null && !targetType.isBlank()) {
            page = auditLogRepository.findAllByTargetTypeOrderByCreatedAtDesc(
                    targetType.trim().toUpperCase(),
                    bounded
            );
        } else {
            page = auditLogRepository.findAllByOrderByCreatedAtDesc(bounded);
        }
        return page.map(this::toResponse);
    }

    private AuditLogResponse toResponse(AuditLog log) {
        return new AuditLogResponse(
                log.getId(),
                log.getActorUser().getId(),
                log.getActorUser().getEmail(),
                log.getActorRole(),
                log.getAction(),
                log.getTargetType(),
                log.getTargetId(),
                log.getMetadataJson(),
                log.getIpAddress(),
                log.getCreatedAt()
        );
    }
}
