package com.example.hireflow.controller;

import com.example.hireflow.dto.company.*;
import com.example.hireflow.security.CustomUserDetails;
import com.example.hireflow.service.CompanyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/provider/companies")
@RequiredArgsConstructor
@PreAuthorize("hasRole('JOB_PROVIDER')")
public class ProviderCompanyController {

    private final CompanyService companyService;

    @PostMapping
    public ResponseEntity<CompanyProviderResponse> createCompany(
            Authentication authentication,
            @Valid @RequestBody CompanyCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(companyService.createCompany(getUserId(authentication), request));
    }

    @GetMapping
    public ResponseEntity<List<CompanyProviderResponse>> getMyCompanies(Authentication authentication) {
        return ResponseEntity.ok(companyService.getMyCompanies(getUserId(authentication)));
    }

    @PutMapping("/{companyId}")
    public ResponseEntity<CompanyProviderResponse> updateCompany(
            Authentication authentication,
            @PathVariable Long companyId,
            @Valid @RequestBody CompanyUpdateRequest request
    ) {
        return ResponseEntity.ok(companyService.updateCompany(getUserId(authentication), companyId, request));
    }

    @PostMapping(value = "/{companyId}/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CompanyProviderResponse> uploadLogo(
            Authentication authentication,
            @PathVariable Long companyId,
            @RequestPart("file") MultipartFile file
    ) {
        return ResponseEntity.ok(companyService.uploadLogo(getUserId(authentication), companyId, file));
    }

    @PostMapping("/{companyId}/submit-verification")
    public ResponseEntity<CompanyProviderResponse> submitForVerification(
            Authentication authentication,
            @PathVariable Long companyId,
            @Valid @RequestBody(required = false) CompanySubmitVerificationRequest request
    ) {
        return ResponseEntity.ok(companyService.submitForVerification(getUserId(authentication), companyId, request));
    }

    @GetMapping("/{companyId}/verifications")
    public ResponseEntity<List<CompanyVerificationResponse>> getVerificationHistory(
            Authentication authentication,
            @PathVariable Long companyId
    ) {
        return ResponseEntity.ok(companyService.getMyVerificationHistory(getUserId(authentication), companyId));
    }

    private Long getUserId(Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        return userDetails.getUserId();
    }
}
