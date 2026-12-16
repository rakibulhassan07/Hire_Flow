package com.example.hireflow.repository;

import com.example.hireflow.entity.CompanyVerification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CompanyVerificationRepository extends JpaRepository<CompanyVerification, Long> {

    List<CompanyVerification> findAllByCompanyIdOrderByCreatedAtDesc(Long companyId);
}
