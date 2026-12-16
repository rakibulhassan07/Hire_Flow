package com.example.hireflow.service;

import com.example.hireflow.entity.Job;
import com.example.hireflow.entity.type.JobStatus;
import com.example.hireflow.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Centralizes legal job status transitions across provider and admin workflows.
 */
@Component
public class JobStatusTransitionPolicy {

    public void validateEditable(Job job) {
        if (job.getStatus() == JobStatus.CLOSED) {
            throw new BadRequestException("Closed jobs cannot be edited");
        }
    }

    public void validateCanPublish(Job job, Instant now) {
        if (job.getStatus() == JobStatus.CLOSED || job.getStatus() == JobStatus.REJECTED) {
            throw new BadRequestException("Closed or rejected jobs cannot be published directly");
        }
        if (job.getStatus() == JobStatus.PUBLISHED) {
            throw new BadRequestException("Job is already published");
        }
        if (job.getApplicationDeadline() != null && !job.getApplicationDeadline().isAfter(now)) {
            throw new BadRequestException("Cannot publish a job whose application deadline has passed");
        }
    }

    public void validateCanPause(Job job) {
        if (job.getStatus() != JobStatus.PUBLISHED) {
            throw new BadRequestException("Only published jobs can be paused");
        }
    }

    public void validateCanClose(Job job) {
        if (job.getStatus() == JobStatus.CLOSED) {
            throw new BadRequestException("Job is already closed");
        }
    }

    public void validateAdminModeration(Job job, JobStatus targetStatus, String moderationNote) {
        if (targetStatus != JobStatus.PUBLISHED
                && targetStatus != JobStatus.REJECTED
                && targetStatus != JobStatus.PAUSED
                && targetStatus != JobStatus.CLOSED) {
            throw new BadRequestException("Invalid moderation target status: " + targetStatus);
        }
        if (targetStatus == JobStatus.REJECTED && (moderationNote == null || moderationNote.isBlank())) {
            throw new BadRequestException("Moderation note is required when rejecting a job");
        }
        if (targetStatus == JobStatus.PUBLISHED
                && job.getApplicationDeadline() != null
                && !job.getApplicationDeadline().isAfter(Instant.now())) {
            throw new BadRequestException("Cannot approve a job whose application deadline has passed");
        }
    }
}
