package com.example.hireflow.dto.interview;

import com.example.hireflow.entity.type.InterviewStatus;
import com.example.hireflow.entity.type.InterviewType;

import java.time.Instant;

public record InterviewResponse(
        Long id,
        Long applicationId,
        Long jobId,
        String jobTitle,
        String companyName,
        InterviewType interviewType,
        Instant scheduledStart,
        Instant scheduledEnd,
        String timezone,
        String meetingLocationOrLink,
        String notes,
        InterviewStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
