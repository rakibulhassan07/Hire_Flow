package com.example.hireflow.mapper;

import com.example.hireflow.dto.company.CompanyProviderResponse;
import com.example.hireflow.dto.company.CompanyPublicResponse;
import com.example.hireflow.dto.company.CompanyVerificationResponse;
import com.example.hireflow.entity.Company;
import com.example.hireflow.entity.CompanyVerification;
import com.example.hireflow.entity.type.VerificationStatus;
import org.springframework.stereotype.Component;

@Component
public class CompanyMapper {

    public CompanyProviderResponse toProviderResponse(Company company) {
        String logoUrl = company.getLogoStorageKey() != null
                ? "/api/v1/companies/" + company.getSlug() + "/logo"
                : null;
        return new CompanyProviderResponse(
                company.getId(),
                company.getName(),
                company.getSlug(),
                company.getDescription(),
                company.getIndustry(),
                company.getCompanySize(),
                company.getWebsite(),
                logoUrl,
                company.getHeadquarters(),
                company.getContactEmail(),
                company.getContactPhone(),
                company.getVerificationStatus(),
                company.getVerifiedAt(),
                company.getRejectionReason(),
                company.getCreatedAt(),
                company.getUpdatedAt()
        );
    }

    public CompanyPublicResponse toPublicResponse(Company company) {
        String logoUrl = company.getLogoStorageKey() != null
                ? "/api/v1/companies/" + company.getSlug() + "/logo"
                : null;
        boolean verified = company.getVerificationStatus() == VerificationStatus.VERIFIED;
        return new CompanyPublicResponse(
                company.getId(),
                company.getName(),
                company.getSlug(),
                company.getDescription(),
                company.getIndustry(),
                company.getCompanySize(),
                company.getWebsite(),
                logoUrl,
                company.getHeadquarters(),
                company.getVerificationStatus(),
                verified,
                company.getVerifiedAt(),
                company.getCreatedAt()
        );
    }

    public CompanyVerificationResponse toVerificationResponse(CompanyVerification verification) {
        return new CompanyVerificationResponse(
                verification.getId(),
                verification.getCompany().getId(),
                verification.getPreviousStatus(),
                verification.getNewStatus(),
                verification.getNotes(),
                verification.getCreatedAt(),
                verification.getReviewedAt()
        );
    }
}
