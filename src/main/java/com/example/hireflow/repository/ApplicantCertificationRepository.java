package com.example.hireflow.repository;

import com.example.hireflow.entity.ApplicantCertification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApplicantCertificationRepository extends JpaRepository<ApplicantCertification, Long> {

    List<ApplicantCertification> findAllByProfileIdOrderByIssueDateDesc(Long profileId);

    Optional<ApplicantCertification> findByIdAndProfileUserId(Long id, Long userId);

    long countByProfileId(Long profileId);
}
