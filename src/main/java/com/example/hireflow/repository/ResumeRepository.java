package com.example.hireflow.repository;

import com.example.hireflow.entity.Resume;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, Long> {

    List<Resume> findAllByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(Long userId);

    Optional<Resume> findByIdAndDeletedAtIsNull(Long id);

    Optional<Resume> findByIdAndUserIdAndDeletedAtIsNull(Long id, Long userId);

    long countByUserIdAndDeletedAtIsNull(Long userId);
}
