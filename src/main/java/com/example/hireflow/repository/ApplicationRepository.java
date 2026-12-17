package com.example.hireflow.repository;

import com.example.hireflow.entity.Application;
import com.example.hireflow.entity.type.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    boolean existsByJobIdAndApplicantUserId(Long jobId, Long applicantUserId);

    Optional<Application> findByIdAndApplicantUserId(Long id, Long applicantUserId);

    Optional<Application> findByIdAndJobCreatedByUserId(Long id, Long providerUserId);

    Page<Application> findAllByApplicantUserId(Long applicantUserId, Pageable pageable);

    Page<Application> findAllByJobIdAndJobCreatedByUserId(Long jobId, Long providerUserId, Pageable pageable);

    Page<Application> findAllByJobIdAndJobCreatedByUserIdAndStatus(
            Long jobId,
            Long providerUserId,
            ApplicationStatus status,
            Pageable pageable
    );

    boolean existsByResumeIdAndJobCreatedByUserId(Long resumeId, Long providerUserId);
}
