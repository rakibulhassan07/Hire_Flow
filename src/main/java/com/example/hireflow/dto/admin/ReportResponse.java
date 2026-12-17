package com.example.hireflow.dto.admin;

import com.example.hireflow.entity.type.ReportStatus;
import com.example.hireflow.entity.type.ReportTargetType;

import java.time.Instant;

public record ReportResponse(
        Long id,
        Long reporterUserId,
        String reporterEmail,
        ReportTargetType targetType,
        Long targetId,
        String reason,
        String details,
        ReportStatus status,
        Long resolvedById,
        String resolutionNote,
        Instant createdAt,
        Instant resolvedAt
) {
}
