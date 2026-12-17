package com.example.hireflow.dto.application;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record ApplicationCreateRequest(

        @NotNull(message = "Job ID is required")
        Long jobId,

        Long resumeId,

        @Size(max = 10000, message = "Cover letter cannot exceed 10000 characters")
        String coverLetter,

        Map<@NotBlank @Size(max = 200) String, @Size(max = 2000) String> screeningAnswers
) {
}
