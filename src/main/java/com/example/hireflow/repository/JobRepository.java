package com.example.hireflow.repository;

import com.example.hireflow.entity.Job;
import com.example.hireflow.entity.type.JobStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface JobRepository extends JpaRepository<Job, Long>, JpaSpecificationExecutor<Job> {

    Optional<Job> findByIdAndCreatedByUserIdAndDeletedAtIsNull(Long id, Long createdByUserId);

    Optional<Job> findByIdAndDeletedAtIsNull(Long id);

    Optional<Job> findBySlugAndDeletedAtIsNull(String slug);

    boolean existsBySlug(String slug);

    Page<Job> findAllByCreatedByUserIdAndDeletedAtIsNull(Long createdByUserId, Pageable pageable);

    Page<Job> findAllByStatusAndDeletedAtIsNull(JobStatus status, Pageable pageable);

    long countByDeletedAtIsNull();

    long countByStatusAndDeletedAtIsNull(JobStatus status);
}
