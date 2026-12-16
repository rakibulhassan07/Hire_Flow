package com.example.hireflow.dto.job;

import com.example.hireflow.entity.type.JobStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record JobModerationRequest(

        @NotNull(message = "Moderation status is required")
        JobStatus status,

        @Size(max = 1000)
        String moderationNote
) {
}
