package com.example.hireflow.repository;

import com.example.hireflow.entity.SavedJob;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SavedJobRepository extends JpaRepository<SavedJob, Long> {

    boolean existsByApplicantUserIdAndJobId(Long applicantUserId, Long jobId);

    Optional<SavedJob> findByApplicantUserIdAndJobId(Long applicantUserId, Long jobId);

    Page<SavedJob> findAllByApplicantUserIdAndJobDeletedAtIsNull(Long applicantUserId, Pageable pageable);

    void deleteByApplicantUserIdAndJobId(Long applicantUserId, Long jobId);
}
