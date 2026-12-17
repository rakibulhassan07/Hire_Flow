package com.example.hireflow.dto.interview;

import com.example.hireflow.entity.type.InterviewType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record InterviewCreateRequest(

        @NotNull(message = "Interview type is required")
        InterviewType interviewType,

        @NotNull(message = "Scheduled start time is required")
        Instant scheduledStart,

        @NotNull(message = "Scheduled end time is required")
        Instant scheduledEnd,

        @Size(max = 64, message = "Timezone cannot exceed 64 characters")
        String timezone,

        @NotBlank(message = "Meeting location or link is required")
        @Size(max = 500, message = "Meeting location or link cannot exceed 500 characters")
        String meetingLocationOrLink,

        @Size(max = 2000, message = "Notes cannot exceed 2000 characters")
        String notes
) {
}
