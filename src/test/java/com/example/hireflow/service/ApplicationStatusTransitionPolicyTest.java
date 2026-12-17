package com.example.hireflow.service;

import com.example.hireflow.entity.type.ApplicationStatus;
import com.example.hireflow.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ApplicationStatusTransitionPolicyTest {

    private final ApplicationStatusTransitionPolicy policy = new ApplicationStatusTransitionPolicy();

    @Test
    void enforcesPipelineStageOrderAndTerminalStates() {
        assertDoesNotThrow(() -> policy.validateProviderTransition(ApplicationStatus.SUBMITTED, ApplicationStatus.UNDER_REVIEW));
        assertDoesNotThrow(() -> policy.validateProviderTransition(ApplicationStatus.UNDER_REVIEW, ApplicationStatus.SHORTLISTED));
        assertDoesNotThrow(() -> policy.validateProviderTransition(ApplicationStatus.SHORTLISTED, ApplicationStatus.INTERVIEW));
        assertDoesNotThrow(() -> policy.validateProviderTransition(ApplicationStatus.INTERVIEW, ApplicationStatus.OFFERED));
        assertDoesNotThrow(() -> policy.validateProviderTransition(ApplicationStatus.OFFERED, ApplicationStatus.HIRED));
        assertDoesNotThrow(() -> policy.validateProviderTransition(ApplicationStatus.SUBMITTED, ApplicationStatus.REJECTED));

        // Invalid jumps or terminal mutations
        assertThrows(BadRequestException.class, () -> policy.validateProviderTransition(ApplicationStatus.SUBMITTED, ApplicationStatus.HIRED));
        assertThrows(BadRequestException.class, () -> policy.validateProviderTransition(ApplicationStatus.INTERVIEW, ApplicationStatus.SUBMITTED));
        assertThrows(BadRequestException.class, () -> policy.validateProviderTransition(ApplicationStatus.WITHDRAWN, ApplicationStatus.UNDER_REVIEW));
        assertThrows(BadRequestException.class, () -> policy.validateProviderTransition(ApplicationStatus.HIRED, ApplicationStatus.REJECTED));
        assertThrows(BadRequestException.class, () -> policy.validateProviderTransition(ApplicationStatus.REJECTED, ApplicationStatus.SHORTLISTED));

        // Applicant withdrawal rules
        assertDoesNotThrow(() -> policy.validateApplicantWithdrawal(ApplicationStatus.SUBMITTED));
        assertDoesNotThrow(() -> policy.validateApplicantWithdrawal(ApplicationStatus.INTERVIEW));
        assertThrows(BadRequestException.class, () -> policy.validateApplicantWithdrawal(ApplicationStatus.HIRED));
        assertThrows(BadRequestException.class, () -> policy.validateApplicantWithdrawal(ApplicationStatus.REJECTED));
        assertThrows(BadRequestException.class, () -> policy.validateApplicantWithdrawal(ApplicationStatus.WITHDRAWN));
    }
}
