package com.example.hireflow.dto.applicant;

import com.example.hireflow.entity.type.ProficiencyLevel;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SkillRequest(
        @NotBlank(message = "Skill name is required")
        @Size(max = 100)
        String skillName,

        @NotNull(message = "Proficiency level is required")
        ProficiencyLevel proficiencyLevel,

        @Min(0)
        Integer yearsOfExperience
) {
}
