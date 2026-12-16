package com.example.hireflow.repository;

import com.example.hireflow.entity.ApplicantEducation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApplicantEducationRepository extends JpaRepository<ApplicantEducation, Long> {

    List<ApplicantEducation> findAllByProfileIdOrderByStartDateDesc(Long profileId);

    Optional<ApplicantEducation> findByIdAndProfileUserId(Long id, Long userId);

    long countByProfileId(Long profileId);
}
