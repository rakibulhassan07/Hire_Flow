package com.example.hireflow.controller;

import com.example.hireflow.dto.company.CompanyProviderResponse;
import com.example.hireflow.dto.company.CompanyVerificationDecisionRequest;
import com.example.hireflow.entity.type.VerificationStatus;
import com.example.hireflow.security.CustomUserDetails;
import com.example.hireflow.service.CompanyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/companies")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminCompanyController {

    private final CompanyService companyService;

    @GetMapping
    public ResponseEntity<Page<CompanyProviderResponse>> listCompanies(
            @RequestParam(required = false) VerificationStatus status,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(companyService.listAdminCompanies(status, pageable));
    }

    @GetMapping("/pending")
    public ResponseEntity<Page<CompanyProviderResponse>> listPendingCompanies(
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(companyService.listPendingCompanies(pageable));
    }

    @PatchMapping("/{companyId}/verification")
    public ResponseEntity<CompanyProviderResponse> reviewVerification(
            Authentication authentication,
            @PathVariable Long companyId,
            @Valid @RequestBody CompanyVerificationDecisionRequest request
    ) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        return ResponseEntity.ok(companyService.reviewVerification(userDetails.getUserId(), companyId, request));
    }
}
