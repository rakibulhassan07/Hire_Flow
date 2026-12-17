package com.example.hireflow.mapper;

import com.example.hireflow.dto.application.ApplicationApplicantResponse;
import com.example.hireflow.dto.application.ApplicationProviderResponse;
import com.example.hireflow.dto.application.ApplicationStatusHistoryResponse;
import com.example.hireflow.entity.*;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ApplicationMapper {

    public ApplicationStatusHistoryResponse toHistoryResponse(ApplicationStatusHistory entry) {
        return new ApplicationStatusHistoryResponse(
                entry.getId(),
                entry.getFromStatus(),
                entry.getToStatus(),
                entry.getChangedByUser().getRole(),
                entry.getReason(),
                entry.getChangedAt()
        );
    }

    public ApplicationApplicantResponse toApplicantResponse(
            Application app,
            List<ApplicationStatusHistoryResponse> history
    ) {
        Job job = app.getJob();
        Company company = job.getCompany();

        return new ApplicationApplicantResponse(
                app.getId(),
                job.getId(),
                job.getTitle(),
                job.getSlug(),
                company.getName(),
                company.getSlug(),
                app.getResume().getId(),
                app.getResumeFilenameSnapshot(),
                app.getCoverLetter(),
                app.getStatus(),
                app.getAppliedAt(),
                app.getUpdatedAt(),
                app.getWithdrawnAt(),
                history
        );
    }

    public ApplicationProviderResponse toProviderResponse(
            Application app,
            ApplicantProfile profile,
            List<ApplicationStatusHistoryResponse> history
    ) {
        User applicant = app.getApplicantUser();
        String fullName = (applicant.getFirstName() + " " + applicant.getLastName()).trim();
        String resumeDownloadUrl = "/api/v1/resumes/" + app.getResume().getId() + "/download";

        return new ApplicationProviderResponse(
                app.getId(),
                app.getJob().getId(),
                app.getJob().getTitle(),
                applicant.getId(),
                fullName,
                applicant.getEmail(),
                profile != null ? profile.getHeadline() : null,
                profile != null ? profile.getLocation() : null,
                profile != null ? profile.getYearsOfExperience() : null,
                profile != null ? profile.getExpectedSalary() : null,
                app.getResume().getId(),
                resumeDownloadUrl,
                app.getResumeFilenameSnapshot(),
                app.getCoverLetter(),
                app.getScreeningAnswersJson(),
                app.getStatus(),
                app.getProviderInternalNotes(),
                app.getAppliedAt(),
                app.getUpdatedAt(),
                app.getWithdrawnAt(),
                history
        );
    }
}
