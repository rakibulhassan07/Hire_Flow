package com.example.hireflow.repository;

import com.example.hireflow.entity.Interview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InterviewRepository extends JpaRepository<Interview, Long> {

    List<Interview> findAllByApplicationIdOrderByScheduledStartAsc(Long applicationId);

    Optional<Interview> findByIdAndApplicationJobCreatedByUserId(Long id, Long providerUserId);

    Optional<Interview> findByIdAndApplicationApplicantUserId(Long id, Long applicantUserId);

    List<Interview> findAllByApplicationApplicantUserIdOrderByScheduledStartAsc(Long applicantUserId);
}
