package com.example.hireflow.dto.admin;

public record AuditLogCleanupResponse(
        long deletedCount,
        String message
) {
}
