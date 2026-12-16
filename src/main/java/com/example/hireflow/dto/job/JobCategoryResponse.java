package com.example.hireflow.dto.job;

public record JobCategoryResponse(
        Long id,
        String name,
        String slug,
        boolean active
) {
}
