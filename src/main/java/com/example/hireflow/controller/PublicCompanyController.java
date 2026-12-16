package com.example.hireflow.controller;

import com.example.hireflow.dto.company.CompanyPublicResponse;
import com.example.hireflow.service.CompanyService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/companies")
@RequiredArgsConstructor
public class PublicCompanyController {

    private final CompanyService companyService;

    @GetMapping("/{companySlug}")
    public ResponseEntity<CompanyPublicResponse> getPublicCompany(@PathVariable String companySlug) {
        return ResponseEntity.ok(companyService.getPublicCompanyBySlug(companySlug));
    }

    @GetMapping("/{companySlug}/logo")
    public ResponseEntity<Resource> getCompanyLogo(@PathVariable String companySlug) {
        CompanyService.LogoDownload download = companyService.getPublicCompanyLogo(companySlug);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.contentType()))
                .header("X-Content-Type-Options", "nosniff")
                .body(download.resource());
    }
}
