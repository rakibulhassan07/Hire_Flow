package com.example.hireflow.dto.savedjob;

import com.example.hireflow.dto.job.JobPublicResponse;

import java.time.Instant;

public record SavedJobResponse(
        Long id,
        JobPublicResponse job,
        Instant savedAt
) {
}
