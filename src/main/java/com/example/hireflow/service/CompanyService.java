package com.example.hireflow.service;

import com.example.hireflow.dto.company.*;
import com.example.hireflow.entity.Company;
import com.example.hireflow.entity.CompanyVerification;
import com.example.hireflow.entity.User;
import com.example.hireflow.entity.type.NotificationEventType;
import com.example.hireflow.entity.type.RoleType;
import com.example.hireflow.entity.type.VerificationStatus;
import com.example.hireflow.exception.BadRequestException;
import com.example.hireflow.exception.DuplicateResourceException;
import com.example.hireflow.exception.ResourceNotFoundException;
import com.example.hireflow.mapper.CompanyMapper;
import com.example.hireflow.repository.CompanyRepository;
import com.example.hireflow.repository.CompanyVerificationRepository;
import com.example.hireflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final CompanyVerificationRepository verificationRepository;
    private final UserRepository userRepository;
    private final CompanyMapper companyMapper;
    private final FileStorageService fileStorageService;
    private final ApplicationEventPublisher eventPublisher;
    private final AuditLogService auditLogService;

    public CompanyProviderResponse createCompany(Long providerUserId, CompanyCreateRequest request) {
        User owner = getProviderUser(providerUserId);

        if (companyRepository.existsByOwnerUserId(providerUserId)) {
            throw new DuplicateResourceException("Provider already owns a company profile");
        }

        String slug = generateUniqueSlug(request.name());

        Company company = Company.builder()
                .ownerUser(owner)
                .name(request.name().trim())
                .slug(slug)
                .description(trimOrNull(request.description()))
                .industry(trimOrNull(request.industry()))
                .companySize(trimOrNull(request.companySize()))
                .website(trimOrNull(request.website()))
                .headquarters(trimOrNull(request.headquarters()))
                .contactEmail(normalizeEmailOrNull(request.contactEmail()))
                .contactPhone(trimOrNull(request.contactPhone()))
                .verificationStatus(VerificationStatus.UNVERIFIED)
                .build();

        return companyMapper.toProviderResponse(companyRepository.save(company));
    }

    @Transactional(readOnly = true)
    public List<CompanyProviderResponse> getMyCompanies(Long providerUserId) {
        return companyRepository.findAllByOwnerUserIdAndDeletedAtIsNull(providerUserId)
                .stream()
                .map(companyMapper::toProviderResponse)
                .toList();
    }

    public CompanyProviderResponse updateCompany(Long providerUserId, Long companyId, CompanyUpdateRequest request) {
        Company company = companyRepository.findByIdAndOwnerUserIdAndDeletedAtIsNull(companyId, providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));

        company.setName(request.name().trim());
        company.setDescription(trimOrNull(request.description()));
        company.setIndustry(trimOrNull(request.industry()));
        company.setCompanySize(trimOrNull(request.companySize()));
        company.setWebsite(trimOrNull(request.website()));
        company.setHeadquarters(trimOrNull(request.headquarters()));
        company.setContactEmail(normalizeEmailOrNull(request.contactEmail()));
        company.setContactPhone(trimOrNull(request.contactPhone()));

        return companyMapper.toProviderResponse(companyRepository.save(company));
    }

    public CompanyProviderResponse uploadLogo(Long providerUserId, Long companyId, MultipartFile file) {
        Company company = companyRepository.findByIdAndOwnerUserIdAndDeletedAtIsNull(companyId, providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));

        FileStorageService.StoredFile stored = fileStorageService.storeCompanyLogo(file);
        String oldKey = company.getLogoStorageKey();
        company.setLogoStorageKey(stored.storageKey());
        Company saved = companyRepository.save(company);

        if (oldKey != null && !oldKey.isBlank()) {
            fileStorageService.deleteQuietly(oldKey);
        }

        return companyMapper.toProviderResponse(saved);
    }

    public CompanyProviderResponse submitForVerification(
            Long providerUserId,
            Long companyId,
            CompanySubmitVerificationRequest request
    ) {
        Company company = companyRepository.findByIdAndOwnerUserIdAndDeletedAtIsNull(companyId, providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));

        VerificationStatus previous = company.getVerificationStatus();
        if (previous == VerificationStatus.PENDING) {
            throw new BadRequestException("Company verification is already pending review");
        }
        if (previous == VerificationStatus.VERIFIED) {
            throw new BadRequestException("Company is already verified");
        }

        company.setVerificationStatus(VerificationStatus.PENDING);
        company.setRejectionReason(null);
        Company saved = companyRepository.save(company);

        CompanyVerification audit = CompanyVerification.builder()
                .company(saved)
                .submittedBy(saved.getOwnerUser())
                .previousStatus(previous)
                .newStatus(VerificationStatus.PENDING)
                .notes(request != null ? trimOrNull(request.notes()) : null)
                .build();
        verificationRepository.save(audit);

        return companyMapper.toProviderResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<CompanyVerificationResponse> getMyVerificationHistory(Long providerUserId, Long companyId) {
        Company company = companyRepository.findByIdAndOwnerUserIdAndDeletedAtIsNull(companyId, providerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));

        return verificationRepository.findAllByCompanyIdOrderByCreatedAtDesc(company.getId())
                .stream()
                .map(companyMapper::toVerificationResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CompanyPublicResponse getPublicCompanyBySlug(String slug) {
        Company company = companyRepository.findBySlugAndDeletedAtIsNull(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));
        return companyMapper.toPublicResponse(company);
    }

    @Transactional(readOnly = true)
    public LogoDownload getPublicCompanyLogo(String slug) {
        Company company = companyRepository.findBySlugAndDeletedAtIsNull(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));
        if (company.getLogoStorageKey() == null || company.getLogoStorageKey().isBlank()) {
            throw new ResourceNotFoundException("Company logo not found");
        }
        Resource resource = fileStorageService.loadLogoAsResource(company.getLogoStorageKey());
        String contentType = detectLogoContentType(company.getLogoStorageKey());
        return new LogoDownload(resource, contentType);
    }

    // --- Admin Verification Controls ---

    @Transactional(readOnly = true)
    public Page<CompanyProviderResponse> listAdminCompanies(VerificationStatus status, Pageable pageable) {
        Page<Company> page = status == null
                ? companyRepository.findAllByDeletedAtIsNull(pageable)
                : companyRepository.findAllByVerificationStatusAndDeletedAtIsNull(status, pageable);
        return page.map(companyMapper::toProviderResponse);
    }

    @Transactional(readOnly = true)
    public Page<CompanyProviderResponse> listPendingCompanies(Pageable pageable) {
        return companyRepository.findAllByVerificationStatusAndDeletedAtIsNull(VerificationStatus.PENDING, pageable)
                .map(companyMapper::toProviderResponse);
    }

    public CompanyProviderResponse reviewVerification(
            Long adminUserId,
            Long companyId,
            CompanyVerificationDecisionRequest request
    ) {
        if (request.status() != VerificationStatus.VERIFIED && request.status() != VerificationStatus.REJECTED) {
            throw new BadRequestException("Verification decision must be VERIFIED or REJECTED");
        }
        String notes = trimOrNull(request.notes());
        if (request.status() == VerificationStatus.REJECTED && notes == null) {
            throw new BadRequestException("Rejection reason notes are required when rejecting a company");
        }

        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found"));
        if (admin.getRole() != RoleType.ADMIN) {
            throw new BadRequestException("Only admins can verify companies");
        }

        Company company = companyRepository.findByIdAndDeletedAtIsNull(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));

        VerificationStatus previous = company.getVerificationStatus();
        Instant now = Instant.now();

        company.setVerificationStatus(request.status());
        if (request.status() == VerificationStatus.VERIFIED) {
            company.setVerifiedAt(now);
            company.setVerifiedByUser(admin);
            company.setRejectionReason(null);
        } else {
            company.setVerifiedAt(null);
            company.setVerifiedByUser(admin);
            company.setRejectionReason(notes);
        }

        Company saved = companyRepository.save(company);

        CompanyVerification audit = CompanyVerification.builder()
                .company(saved)
                .submittedBy(saved.getOwnerUser())
                .reviewedBy(admin)
                .previousStatus(previous)
                .newStatus(request.status())
                .notes(notes)
                .reviewedAt(now)
                .build();
        CompanyVerification savedAudit = verificationRepository.save(audit);

        Map<String, Object> auditMeta = new LinkedHashMap<>();
        auditMeta.put("previousStatus", previous.name());
        auditMeta.put("newStatus", request.status().name());
        if (notes != null) {
            auditMeta.put("notes", notes);
        }
        auditLogService.record(adminUserId, "COMPANY_VERIFICATION_DECISION", "COMPANY", saved.getId(), auditMeta, null);

        eventPublisher.publishEvent(new NotificationDomainEvent(
                saved.getOwnerUser().getId(),
                NotificationEventType.COMPANY_VERIFICATION_RESULT,
                "Company verification " + request.status().name().toLowerCase(Locale.ROOT),
                "Verification status for " + saved.getName() + " is now " + request.status()
                        + (notes != null ? ": " + notes : "."),
                "COMPANY",
                saved.getId(),
                "co-ver:" + savedAudit.getId(),
                true
        ));

        return companyMapper.toProviderResponse(saved);
    }

    private User getProviderUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getRole() != RoleType.JOB_PROVIDER) {
            throw new BadRequestException("Only job providers can manage company profiles");
        }
        return user;
    }

    private String generateUniqueSlug(String name) {
        String base = SlugUtil.toSlug(name);
        if (base.length() > 200) {
            base = base.substring(0, 200);
        }
        String candidate = base;
        int suffix = 2;
        while (companyRepository.existsBySlug(candidate)) {
            candidate = base + "-" + suffix++;
        }
        return candidate;
    }

    private String detectLogoContentType(String storageKey) {
        String lower = storageKey.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        return "image/jpeg";
    }

    private String trimOrNull(String value) {
        return value != null && !value.isBlank() ? value.trim() : null;
    }

    private String normalizeEmailOrNull(String value) {
        return value != null && !value.isBlank() ? value.trim().toLowerCase(Locale.ROOT) : null;
    }

    public record LogoDownload(Resource resource, String contentType) {
    }
}
