package com.example.hireflow.dto.application;

import com.example.hireflow.entity.type.ApplicationStatus;
import com.example.hireflow.entity.type.RoleType;

import java.time.Instant;

public record ApplicationStatusHistoryResponse(
        Long id,
        ApplicationStatus fromStatus,
        ApplicationStatus toStatus,
        RoleType changedByRole,
        String reason,
        Instant changedAt
) {
}
