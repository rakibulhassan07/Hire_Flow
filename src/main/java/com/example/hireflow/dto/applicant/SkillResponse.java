package com.example.hireflow.dto.applicant;

import com.example.hireflow.entity.type.ProficiencyLevel;

import java.time.Instant;

public record SkillResponse(
        Long id,
        String skillName,
        ProficiencyLevel proficiencyLevel,
        Integer yearsOfExperience,
        Instant createdAt
) {
}
