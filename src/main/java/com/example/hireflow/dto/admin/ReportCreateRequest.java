package com.example.hireflow.dto.admin;

import com.example.hireflow.entity.type.ReportTargetType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReportCreateRequest(

        @NotNull(message = "Target type is required")
        ReportTargetType targetType,

        @NotNull(message = "Target ID is required")
        Long targetId,

        @NotBlank(message = "Reason is required")
        @Size(max = 200, message = "Reason cannot exceed 200 characters")
        String reason,

        @Size(max = 2000, message = "Details cannot exceed 2000 characters")
        String details
) {
}
