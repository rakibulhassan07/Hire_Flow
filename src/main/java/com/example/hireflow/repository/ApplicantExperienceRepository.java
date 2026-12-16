package com.example.hireflow.repository;

import com.example.hireflow.entity.ApplicantExperience;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApplicantExperienceRepository extends JpaRepository<ApplicantExperience, Long> {

    List<ApplicantExperience> findAllByProfileIdOrderByStartDateDesc(Long profileId);

    Optional<ApplicantExperience> findByIdAndProfileUserId(Long id, Long userId);

    long countByProfileId(Long profileId);
}
