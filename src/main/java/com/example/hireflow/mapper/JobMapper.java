package com.example.hireflow.mapper;

import com.example.hireflow.dto.job.JobCategoryResponse;
import com.example.hireflow.dto.job.JobProviderResponse;
import com.example.hireflow.dto.job.JobPublicResponse;
import com.example.hireflow.dto.job.SkillTaxonomyResponse;
import com.example.hireflow.entity.*;
import com.example.hireflow.entity.type.VerificationStatus;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class JobMapper {

    public JobProviderResponse toProviderResponse(Job job) {
        Company company = job.getCompany();
        JobCategory category = job.getCategory();
        List<String> skills = job.getJobSkills().stream()
                .map(js -> js.getSkill().getName())
                .sorted()
                .toList();

        return new JobProviderResponse(
                job.getId(),
                company.getId(),
                company.getName(),
                company.getSlug(),
                category != null ? category.getId() : null,
                category != null ? category.getName() : null,
                job.getTitle(),
                job.getSlug(),
                job.getDescription(),
                job.getResponsibilities(),
                job.getRequirements(),
                job.getQualifications(),
                job.getEmploymentType(),
                job.getWorkplaceType(),
                job.getMinExperienceYears(),
                job.getMaxExperienceYears(),
                job.getSalaryMin(),
                job.getSalaryMax(),
                job.getSalaryCurrency(),
                job.isSalaryVisible(),
                job.getLocation(),
                job.getVacancies(),
                job.getApplicationDeadline(),
                job.getStatus(),
                job.getModerationNote(),
                job.getPublishedAt(),
                skills,
                job.getCreatedAt(),
                job.getUpdatedAt()
        );
    }

    public JobPublicResponse toPublicResponse(Job job) {
        Company company = job.getCompany();
        JobCategory category = job.getCategory();
        List<String> skills = job.getJobSkills().stream()
                .map(js -> js.getSkill().getName())
                .sorted()
                .toList();

        boolean showSalary = job.isSalaryVisible();

        return new JobPublicResponse(
                job.getId(),
                job.getTitle(),
                job.getSlug(),
                job.getDescription(),
                job.getResponsibilities(),
                job.getRequirements(),
                job.getQualifications(),
                job.getEmploymentType(),
                job.getWorkplaceType(),
                job.getMinExperienceYears(),
                job.getMaxExperienceYears(),
                showSalary ? job.getSalaryMin() : null,
                showSalary ? job.getSalaryMax() : null,
                showSalary ? job.getSalaryCurrency() : null,
                showSalary,
                job.getLocation(),
                job.getVacancies(),
                job.getApplicationDeadline(),
                job.getPublishedAt(),
                category != null ? category.getName() : null,
                category != null ? category.getSlug() : null,
                company.getName(),
                company.getSlug(),
                company.getVerificationStatus() == VerificationStatus.VERIFIED,
                skills
        );
    }

    public JobCategoryResponse toCategoryResponse(JobCategory category) {
        return new JobCategoryResponse(
                category.getId(),
                category.getName(),
                category.getSlug(),
                category.isActive()
        );
    }

    public SkillTaxonomyResponse toSkillResponse(Skill skill) {
        return new SkillTaxonomyResponse(skill.getId(), skill.getName(), skill.getSlug());
    }
}
