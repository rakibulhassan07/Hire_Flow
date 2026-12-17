package com.example.hireflow.repository;

import com.example.hireflow.entity.Company;
import com.example.hireflow.entity.type.VerificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    Optional<Company> findByOwnerUserIdAndDeletedAtIsNull(Long ownerUserId);

    Optional<Company> findByIdAndOwnerUserIdAndDeletedAtIsNull(Long id, Long ownerUserId);

    Optional<Company> findByIdAndDeletedAtIsNull(Long id);

    Optional<Company> findBySlugAndDeletedAtIsNull(String slug);

    boolean existsByOwnerUserId(Long ownerUserId);

    boolean existsBySlug(String slug);

    List<Company> findAllByOwnerUserIdAndDeletedAtIsNull(Long ownerUserId);

    Page<Company> findAllByDeletedAtIsNull(Pageable pageable);

    Page<Company> findAllByVerificationStatusAndDeletedAtIsNull(VerificationStatus status, Pageable pageable);

    long countByDeletedAtIsNull();

    long countByVerificationStatusAndDeletedAtIsNull(VerificationStatus status);
}
