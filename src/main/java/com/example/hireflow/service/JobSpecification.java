package com.example.hireflow.service;

import com.example.hireflow.entity.*;
import com.example.hireflow.entity.type.EmploymentType;
import com.example.hireflow.entity.type.JobStatus;
import com.example.hireflow.entity.type.WorkplaceType;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class JobSpecification {

    private JobSpecification() {
    }

    public static Specification<Job> publicSearch(
            String keyword,
            String location,
            Long categoryId,
            String categorySlug,
            EmploymentType employmentType,
            WorkplaceType workplaceType,
            Integer maxExperience,
            BigDecimal minSalary,
            Integer postedWithinDays,
            String skillQuery,
            Instant now
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Mandatory public visibility invariants
            predicates.add(cb.isNull(root.get("deletedAt")));
            predicates.add(cb.equal(root.get("status"), JobStatus.PUBLISHED));
            predicates.add(cb.or(
                    cb.isNull(root.get("applicationDeadline")),
                    cb.greaterThan(root.get("applicationDeadline"), now)
            ));

            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                Join<Job, Company> companyJoin = root.join("company", JoinType.INNER);
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern),
                        cb.like(cb.lower(companyJoin.get("name")), pattern)
                ));
            }

            if (location != null && !location.isBlank()) {
                String pattern = "%" + location.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.like(cb.lower(root.get("location")), pattern));
            }

            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }

            if (categorySlug != null && !categorySlug.isBlank()) {
                Join<Job, JobCategory> categoryJoin = root.join("category", JoinType.INNER);
                predicates.add(cb.equal(cb.lower(categoryJoin.get("slug")), categorySlug.trim().toLowerCase(Locale.ROOT)));
            }

            if (employmentType != null) {
                predicates.add(cb.equal(root.get("employmentType"), employmentType));
            }

            if (workplaceType != null) {
                predicates.add(cb.equal(root.get("workplaceType"), workplaceType));
            }

            if (maxExperience != null) {
                predicates.add(cb.or(
                        cb.isNull(root.get("minExperienceYears")),
                        cb.lessThanOrEqualTo(root.get("minExperienceYears"), maxExperience)
                ));
            }

            if (minSalary != null) {
                predicates.add(cb.isTrue(root.get("salaryVisible")));
                predicates.add(cb.or(
                        cb.greaterThanOrEqualTo(root.get("salaryMax"), minSalary),
                        cb.greaterThanOrEqualTo(root.get("salaryMin"), minSalary)
                ));
            }

            if (postedWithinDays != null && postedWithinDays > 0) {
                Instant cutoff = now.minus(postedWithinDays, ChronoUnit.DAYS);
                predicates.add(cb.greaterThanOrEqualTo(root.get("publishedAt"), cutoff));
            }

            if (skillQuery != null && !skillQuery.isBlank()) {
                query.distinct(true);
                String normalized = skillQuery.trim().toLowerCase(Locale.ROOT);
                Join<Job, JobSkill> jobSkillJoin = root.join("jobSkills", JoinType.INNER);
                Join<JobSkill, Skill> skillJoin = jobSkillJoin.join("skill", JoinType.INNER);
                predicates.add(cb.or(
                        cb.equal(cb.lower(skillJoin.get("name")), normalized),
                        cb.equal(cb.lower(skillJoin.get("slug")), normalized)
                ));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
