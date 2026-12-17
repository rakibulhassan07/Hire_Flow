package com.example.hireflow.dto.interview;

import com.example.hireflow.entity.type.InterviewStatus;
import com.example.hireflow.entity.type.InterviewType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record InterviewUpdateRequest(

        InterviewType interviewType,

        Instant scheduledStart,

        Instant scheduledEnd,

        @Size(max = 64)
        String timezone,

        @Size(max = 500)
        String meetingLocationOrLink,

        @Size(max = 2000)
        String notes,

        @NotNull(message = "Interview status is required")
        InterviewStatus status
) {
}
