package com.example.hireflow.dto.application;

import com.example.hireflow.entity.type.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ApplicationStatusUpdateRequest(

        @NotNull(message = "Target status is required")
        ApplicationStatus status,

        @Size(max = 1000, message = "Reason cannot exceed 1000 characters")
        String reason
) {
}
