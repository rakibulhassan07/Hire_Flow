package com.example.hireflow.service;

import com.example.hireflow.dto.interview.InterviewCreateRequest;
import com.example.hireflow.dto.interview.InterviewResponse;
import com.example.hireflow.dto.interview.InterviewUpdateRequest;
import com.example.hireflow.entity.Application;
import com.example.hireflow.entity.Interview;
import com.example.hireflow.entity.Job;
import com.example.hireflow.entity.User;
import com.example.hireflow.entity.type.ApplicationStatus;
import com.example.hireflow.entity.type.InterviewStatus;
import com.example.hireflow.entity.type.NotificationEventType;
import com.example.hireflow.entity.type.RoleType;
import com.example.hireflow.exception.BadRequestException;
import com.example.hireflow.exception.ResourceNotFoundException;
import com.example.hireflow.repository.ApplicationRepository;
import com.example.hireflow.repository.InterviewRepository;
import com.example.hireflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class InterviewService {

    private final InterviewRepository interviewRepository;
    private final ApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;

    public InterviewResponse scheduleInterview(
            Long providerUserId,
            Long applicationId,
            InterviewCreateRequest request
    ) {
        User provider = userRepository.findById(providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (provider.getRole() != RoleType.JOB_PROVIDER) {
            throw new BadRequestException("Only job providers can schedule interviews");
        }

        Application application = applicationRepository.findByIdAndJobCreatedByUserId(applicationId, providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));

        ApplicationStatus appStatus = application.getStatus();
        if (appStatus == ApplicationStatus.WITHDRAWN
                || appStatus == ApplicationStatus.REJECTED
                || appStatus == ApplicationStatus.HIRED) {
            throw new BadRequestException("Cannot schedule an interview for an application in status " + appStatus);
        }

        validateScheduleWindow(request.scheduledStart(), request.scheduledEnd());
        String timezone = validateTimezone(request.timezone());

        Interview interview = Interview.builder()
                .application(application)
                .interviewType(request.interviewType())
                .scheduledStart(request.scheduledStart())
                .scheduledEnd(request.scheduledEnd())
                .timezone(timezone)
                .meetingLocationOrLink(request.meetingLocationOrLink().trim())
                .notes(trimOrNull(request.notes()))
                .status(InterviewStatus.SCHEDULED)
                .createdByUser(provider)
                .build();

        Interview saved = interviewRepository.save(interview);

        Job job = application.getJob();
        eventPublisher.publishEvent(new NotificationDomainEvent(
                application.getApplicantUser().getId(),
                NotificationEventType.INTERVIEW_SCHEDULED,
                "Interview scheduled for " + job.getTitle(),
                "Your " + saved.getInterviewType() + " interview for " + job.getTitle()
                        + " is scheduled for " + saved.getScheduledStart() + " (" + saved.getTimezone() + ").",
                "INTERVIEW",
                saved.getId(),
                "iv-sched:" + saved.getId(),
                true
        ));

        return toResponse(saved);
    }

    public InterviewResponse updateInterview(
            Long providerUserId,
            Long interviewId,
            InterviewUpdateRequest request
    ) {
        Interview interview = interviewRepository.findByIdAndApplicationJobCreatedByUserId(interviewId, providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview not found"));

        if (interview.getStatus() == InterviewStatus.CANCELLED || interview.getStatus() == InterviewStatus.COMPLETED) {
            throw new BadRequestException("Completed or cancelled interviews cannot be modified");
        }
        if (request.status() == InterviewStatus.SCHEDULED) {
            throw new BadRequestException("Use RESCHEDULED, CANCELLED, or COMPLETED when updating an interview");
        }

        if (request.interviewType() != null) {
            interview.setInterviewType(request.interviewType());
        }
        if (request.timezone() != null && !request.timezone().isBlank()) {
            interview.setTimezone(validateTimezone(request.timezone()));
        }
        if (request.meetingLocationOrLink() != null && !request.meetingLocationOrLink().isBlank()) {
            interview.setMeetingLocationOrLink(request.meetingLocationOrLink().trim());
        }
        if (request.notes() != null) {
            interview.setNotes(trimOrNull(request.notes()));
        }

        Instant newStart = request.scheduledStart() != null ? request.scheduledStart() : interview.getScheduledStart();
        Instant newEnd = request.scheduledEnd() != null ? request.scheduledEnd() : interview.getScheduledEnd();

        if (request.status() == InterviewStatus.RESCHEDULED) {
            validateScheduleWindow(newStart, newEnd);
            interview.setScheduledStart(newStart);
            interview.setScheduledEnd(newEnd);
        } else if (!newEnd.isAfter(newStart)) {
            throw new BadRequestException("Interview end time must be after start time");
        }

        interview.setStatus(request.status());
        Interview saved = interviewRepository.saveAndFlush(interview);

        Application application = saved.getApplication();
        Job job = application.getJob();

        if (request.status() == InterviewStatus.RESCHEDULED) {
            eventPublisher.publishEvent(new NotificationDomainEvent(
                    application.getApplicantUser().getId(),
                    NotificationEventType.INTERVIEW_RESCHEDULED,
                    "Interview rescheduled for " + job.getTitle(),
                    "Your interview for " + job.getTitle() + " has been rescheduled to "
                            + saved.getScheduledStart() + " (" + saved.getTimezone() + ").",
                    "INTERVIEW",
                    saved.getId(),
                    "iv-resched:" + saved.getId() + ":v" + saved.getVersion(),
                    true
            ));
        } else if (request.status() == InterviewStatus.CANCELLED) {
            eventPublisher.publishEvent(new NotificationDomainEvent(
                    application.getApplicantUser().getId(),
                    NotificationEventType.INTERVIEW_CANCELLED,
                    "Interview cancelled for " + job.getTitle(),
                    "Your interview for " + job.getTitle() + " scheduled at "
                            + saved.getScheduledStart() + " has been cancelled.",
                    "INTERVIEW",
                    saved.getId(),
                    "iv-cancel:" + saved.getId() + ":v" + saved.getVersion(),
                    true
            ));
        }

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<InterviewResponse> listProviderApplicationInterviews(Long providerUserId, Long applicationId) {
        applicationRepository.findByIdAndJobCreatedByUserId(applicationId, providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));

        return interviewRepository.findAllByApplicationIdOrderByScheduledStartAsc(applicationId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public InterviewResponse getProviderInterview(Long providerUserId, Long interviewId) {
        Interview interview = interviewRepository.findByIdAndApplicationJobCreatedByUserId(interviewId, providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview not found"));
        return toResponse(interview);
    }

    @Transactional(readOnly = true)
    public List<InterviewResponse> listApplicantInterviews(Long applicantUserId) {
        return interviewRepository.findAllByApplicationApplicantUserIdOrderByScheduledStartAsc(applicantUserId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public InterviewResponse getApplicantInterview(Long applicantUserId, Long interviewId) {
        Interview interview = interviewRepository.findByIdAndApplicationApplicantUserId(interviewId, applicantUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview not found"));
        return toResponse(interview);
    }

    private void validateScheduleWindow(Instant start, Instant end) {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new BadRequestException("Interview end time must be after start time");
        }
        if (!start.isAfter(Instant.now())) {
            throw new BadRequestException("Interview start time must be in the future");
        }
    }

    private String validateTimezone(String timezone) {
        if (timezone == null || timezone.isBlank()) {
            return "UTC";
        }
        try {
            return ZoneId.of(timezone.trim()).getId();
        } catch (Exception ex) {
            throw new BadRequestException("Invalid timezone: " + timezone);
        }
    }

    private InterviewResponse toResponse(Interview interview) {
        Application app = interview.getApplication();
        Job job = app.getJob();
        return new InterviewResponse(
                interview.getId(),
                app.getId(),
                job.getId(),
                job.getTitle(),
                job.getCompany().getName(),
                interview.getInterviewType(),
                interview.getScheduledStart(),
                interview.getScheduledEnd(),
                interview.getTimezone(),
                interview.getMeetingLocationOrLink(),
                interview.getNotes(),
                interview.getStatus(),
                interview.getCreatedAt(),
                interview.getUpdatedAt()
        );
    }

    private String trimOrNull(String value) {
        return value != null && !value.isBlank() ? value.trim() : null;
    }
}
