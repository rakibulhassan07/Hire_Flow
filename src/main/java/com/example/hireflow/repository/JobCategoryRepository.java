package com.example.hireflow.repository;

import com.example.hireflow.entity.JobCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JobCategoryRepository extends JpaRepository<JobCategory, Long> {

    List<JobCategory> findAllByIsActiveTrueOrderByNameAsc();

    Optional<JobCategory> findBySlug(String slug);

    boolean existsByNameIgnoreCase(String name);

    boolean existsBySlug(String slug);
}
