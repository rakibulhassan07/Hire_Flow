package com.example.hireflow.service;

import com.example.hireflow.entity.Resume;
import com.example.hireflow.entity.type.RoleType;
import com.example.hireflow.repository.ApplicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Allows a job provider to download a resume only when an applicant submitted
 * an application using that resume to a job owned by that provider.
 */
@Component
@RequiredArgsConstructor
public class ApplicationResumeAccessPolicy implements ResumeAccessPolicy {

    private final ApplicationRepository applicationRepository;

    @Override
    public boolean canDownload(Resume resume, Long requesterUserId, RoleType requesterRole) {
        if (requesterRole != RoleType.JOB_PROVIDER || requesterUserId == null) {
            return false;
        }
        return applicationRepository.existsByResumeIdAndJobCreatedByUserId(resume.getId(), requesterUserId);
    }
}
