package com.example.hireflow.controller;

import com.example.hireflow.dto.job.JobCategoryResponse;
import com.example.hireflow.dto.job.JobPublicResponse;
import com.example.hireflow.dto.job.SkillTaxonomyResponse;
import com.example.hireflow.entity.type.EmploymentType;
import com.example.hireflow.entity.type.WorkplaceType;
import com.example.hireflow.service.JobService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/jobs")
@RequiredArgsConstructor
public class PublicJobController {

    private final JobService jobService;

    @GetMapping
    public ResponseEntity<Page<JobPublicResponse>> searchJobs(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String categorySlug,
            @RequestParam(required = false) EmploymentType employmentType,
            @RequestParam(required = false) WorkplaceType workplaceType,
            @RequestParam(required = false) Integer maxExperience,
            @RequestParam(required = false) BigDecimal minSalary,
            @RequestParam(required = false) Integer postedWithinDays,
            @RequestParam(required = false) String skill,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "publishedAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return ResponseEntity.ok(jobService.searchPublicJobs(
                keyword,
                location,
                categoryId,
                categorySlug,
                employmentType,
                workplaceType,
                maxExperience,
                minSalary,
                postedWithinDays,
                skill,
                page,
                size,
                sortBy,
                sortDir
        ));
    }

    @GetMapping("/categories")
    public ResponseEntity<List<JobCategoryResponse>> listCategories() {
        return ResponseEntity.ok(jobService.listActiveCategories());
    }

    @GetMapping("/skills")
    public ResponseEntity<List<SkillTaxonomyResponse>> listSkills() {
        return ResponseEntity.ok(jobService.listSkills());
    }

    @GetMapping("/{jobIdOrSlug}")
    public ResponseEntity<JobPublicResponse> getPublicJob(@PathVariable String jobIdOrSlug) {
        return ResponseEntity.ok(jobService.getPublicJob(jobIdOrSlug));
    }
}
