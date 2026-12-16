package com.example.hireflow.repository;

import com.example.hireflow.entity.ApplicantSkill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApplicantSkillRepository extends JpaRepository<ApplicantSkill, Long> {

    List<ApplicantSkill> findAllByProfileIdOrderBySkillNameAsc(Long profileId);

    Optional<ApplicantSkill> findByIdAndProfileUserId(Long id, Long userId);

    boolean existsByProfileIdAndSkillNameIgnoreCase(Long profileId, String skillName);

    long countByProfileId(Long profileId);
}
