package com.example.hireflow.dto.admin;

import com.example.hireflow.entity.type.RoleType;

import java.time.Instant;

public record AuditLogResponse(
        Long id,
        Long actorUserId,
        String actorEmail,
        RoleType actorRole,
        String action,
        String targetType,
        Long targetId,
        String metadataJson,
        String ipAddress,
        Instant createdAt
) {
}
