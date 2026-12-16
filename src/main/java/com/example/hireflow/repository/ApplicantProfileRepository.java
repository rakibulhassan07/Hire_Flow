package com.example.hireflow.repository;

import com.example.hireflow.entity.ApplicantProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ApplicantProfileRepository
        extends JpaRepository<ApplicantProfile, Long> {

    Optional<ApplicantProfile> findByUserId(Long userId);

    Optional<ApplicantProfile> findByUserIdAndDeletedAtIsNull(Long userId);

    boolean existsByUserId(Long userId);

    boolean existsByUserIdAndDeletedAtIsNull(Long userId);
}