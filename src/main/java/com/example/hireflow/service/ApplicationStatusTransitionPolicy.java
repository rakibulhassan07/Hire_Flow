package com.example.hireflow.service;

import com.example.hireflow.entity.type.ApplicationStatus;
import com.example.hireflow.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Enforces legal recruitment pipeline transitions for applicants and job providers.
 */
@Component
public class ApplicationStatusTransitionPolicy {

    private static final Map<ApplicationStatus, Set<ApplicationStatus>> PROVIDER_TRANSITIONS = new EnumMap<>(ApplicationStatus.class);
    private static final Set<ApplicationStatus> TERMINAL_STATUSES = EnumSet.of(
            ApplicationStatus.HIRED,
            ApplicationStatus.REJECTED,
            ApplicationStatus.WITHDRAWN
    );

    static {
        PROVIDER_TRANSITIONS.put(
                ApplicationStatus.SUBMITTED,
                EnumSet.of(ApplicationStatus.UNDER_REVIEW, ApplicationStatus.SHORTLISTED, ApplicationStatus.INTERVIEW, ApplicationStatus.REJECTED)
        );
        PROVIDER_TRANSITIONS.put(
                ApplicationStatus.UNDER_REVIEW,
                EnumSet.of(ApplicationStatus.SHORTLISTED, ApplicationStatus.INTERVIEW, ApplicationStatus.OFFERED, ApplicationStatus.REJECTED)
        );
        PROVIDER_TRANSITIONS.put(
                ApplicationStatus.SHORTLISTED,
                EnumSet.of(ApplicationStatus.INTERVIEW, ApplicationStatus.OFFERED, ApplicationStatus.REJECTED)
        );
        PROVIDER_TRANSITIONS.put(
                ApplicationStatus.INTERVIEW,
                EnumSet.of(ApplicationStatus.OFFERED, ApplicationStatus.HIRED, ApplicationStatus.REJECTED)
        );
        PROVIDER_TRANSITIONS.put(
                ApplicationStatus.OFFERED,
                EnumSet.of(ApplicationStatus.HIRED, ApplicationStatus.REJECTED)
        );
        PROVIDER_TRANSITIONS.put(ApplicationStatus.HIRED, EnumSet.noneOf(ApplicationStatus.class));
        PROVIDER_TRANSITIONS.put(ApplicationStatus.REJECTED, EnumSet.noneOf(ApplicationStatus.class));
        PROVIDER_TRANSITIONS.put(ApplicationStatus.WITHDRAWN, EnumSet.noneOf(ApplicationStatus.class));
    }

    public void validateApplicantWithdrawal(ApplicationStatus currentStatus) {
        if (TERMINAL_STATUSES.contains(currentStatus)) {
            throw new BadRequestException("Application in status " + currentStatus + " cannot be withdrawn");
        }
    }

    public void validateProviderTransition(ApplicationStatus currentStatus, ApplicationStatus targetStatus) {
        if (targetStatus == null) {
            throw new BadRequestException("Target status is required");
        }
        Set<ApplicationStatus> allowed = PROVIDER_TRANSITIONS.getOrDefault(currentStatus, EnumSet.noneOf(ApplicationStatus.class));
        if (!allowed.contains(targetStatus)) {
            throw new BadRequestException("Invalid status transition from " + currentStatus + " to " + targetStatus);
        }
    }
}
