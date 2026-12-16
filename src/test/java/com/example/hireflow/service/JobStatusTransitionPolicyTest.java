package com.example.hireflow.service;

import com.example.hireflow.entity.Job;
import com.example.hireflow.entity.type.JobStatus;
import com.example.hireflow.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JobStatusTransitionPolicyTest {

    private final JobStatusTransitionPolicy policy = new JobStatusTransitionPolicy();

    @Test
    void enforcesPublishPauseCloseAndModerationRules() {
        Instant now = Instant.now();

        Job draft = Job.builder().status(JobStatus.DRAFT).applicationDeadline(now.plus(5, ChronoUnit.DAYS)).build();
        assertDoesNotThrow(() -> policy.validateCanPublish(draft, now));

        Job expiredDraft = Job.builder().status(JobStatus.DRAFT).applicationDeadline(now.minus(1, ChronoUnit.HOURS)).build();
        assertThrows(BadRequestException.class, () -> policy.validateCanPublish(expiredDraft, now));

        Job closed = Job.builder().status(JobStatus.CLOSED).build();
        assertThrows(BadRequestException.class, () -> policy.validateCanPublish(closed, now));
        assertThrows(BadRequestException.class, () -> policy.validateEditable(closed));
        assertThrows(BadRequestException.class, () -> policy.validateCanClose(closed));

        Job rejected = Job.builder().status(JobStatus.REJECTED).build();
        assertThrows(BadRequestException.class, () -> policy.validateCanPublish(rejected, now));

        Job paused = Job.builder().status(JobStatus.PAUSED).build();
        assertThrows(BadRequestException.class, () -> policy.validateCanPause(paused));
        assertDoesNotThrow(() -> policy.validateCanPublish(paused, now));

        Job pending = Job.builder().status(JobStatus.PENDING_REVIEW).build();
        assertThrows(BadRequestException.class, () -> policy.validateAdminModeration(pending, JobStatus.REJECTED, "  "));
        assertDoesNotThrow(() -> policy.validateAdminModeration(pending, JobStatus.REJECTED, "Needs clearer requirements"));
        assertThrows(BadRequestException.class, () -> policy.validateAdminModeration(pending, JobStatus.DRAFT, null));
    }
}
