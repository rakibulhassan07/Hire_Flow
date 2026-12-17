package com.example.hireflow.dto.admin;

import com.example.hireflow.entity.type.ReportStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReportResolutionRequest(

        @NotNull(message = "Report status is required")
        ReportStatus status,

        @Size(max = 1000, message = "Resolution note cannot exceed 1000 characters")
        String resolutionNote
) {
}
