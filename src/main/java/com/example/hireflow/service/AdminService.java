package com.example.hireflow.service;

import com.example.hireflow.dto.admin.AdminDashboardResponse;
import com.example.hireflow.dto.admin.AdminUserStatusUpdateRequest;
import com.example.hireflow.dto.admin.CategoryStatusUpdateRequest;
import com.example.hireflow.dto.job.JobCategoryResponse;
import com.example.hireflow.dto.user.UserResponse;
import com.example.hireflow.entity.JobCategory;
import com.example.hireflow.entity.User;
import com.example.hireflow.entity.type.*;
import com.example.hireflow.exception.BadRequestException;
import com.example.hireflow.exception.ResourceNotFoundException;
import com.example.hireflow.mapper.JobMapper;
import com.example.hireflow.mapper.UserMapper;
import com.example.hireflow.repository.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class AdminService {

    private static final int MAX_PAGE_SIZE = 50;

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;
    private final ReportRepository reportRepository;
    private final JobCategoryRepository jobCategoryRepository;
    private final UserMapper userMapper;
    private final JobMapper jobMapper;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboardMetrics() {
        return new AdminDashboardResponse(
                userRepository.count(),
                userRepository.countByAccountStatus(AccountStatus.ACTIVE),
                userRepository.countByAccountStatus(AccountStatus.SUSPENDED),
                userRepository.countByRole(RoleType.APPLICANT),
                userRepository.countByRole(RoleType.JOB_PROVIDER),
                companyRepository.countByDeletedAtIsNull(),
                companyRepository.countByVerificationStatusAndDeletedAtIsNull(VerificationStatus.PENDING),
                companyRepository.countByVerificationStatusAndDeletedAtIsNull(VerificationStatus.VERIFIED),
                jobRepository.countByDeletedAtIsNull(),
                jobRepository.countByStatusAndDeletedAtIsNull(JobStatus.PUBLISHED),
                jobRepository.countByStatusAndDeletedAtIsNull(JobStatus.PENDING_REVIEW),
                jobRepository.countByStatusAndDeletedAtIsNull(JobStatus.CLOSED),
                applicationRepository.count(),
                reportRepository.countByStatus(ReportStatus.OPEN)
        );
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> listUsers(RoleType role, AccountStatus status, String keyword, Pageable pageable) {
        Pageable bounded = PageRequest.of(
                Math.max(pageable.getPageNumber(), 0),
                Math.min(Math.max(pageable.getPageSize(), 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (role != null) {
                predicates.add(cb.equal(root.get("role"), role));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("accountStatus"), status));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("email")), pattern),
                        cb.like(cb.lower(root.get("firstName")), pattern),
                        cb.like(cb.lower(root.get("lastName")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        return userRepository.findAll(spec, bounded).map(userMapper::toResponse);
    }

    public UserResponse updateUserStatus(Long adminUserId, Long targetUserId, AdminUserStatusUpdateRequest request) {
        if (adminUserId.equals(targetUserId) && request.accountStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Administrators cannot suspend, deactivate, or delete their own account");
        }

        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        AccountStatus previous = target.getAccountStatus();
        target.setAccountStatus(request.accountStatus());
        if (request.accountStatus() != AccountStatus.ACTIVE) {
            int ver = target.getTokenVersion() != null ? target.getTokenVersion() : 0;
            target.setTokenVersion(ver + 1);
        }

        User saved = userRepository.save(target);

        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("previousStatus", previous.name());
        meta.put("newStatus", request.accountStatus().name());
        if (request.reason() != null && !request.reason().isBlank()) {
            meta.put("reason", request.reason().trim());
        }
        auditLogService.record(adminUserId, "USER_STATUS_CHANGED", "USER", saved.getId(), meta, null);

        return userMapper.toResponse(saved);
    }

    public JobCategoryResponse updateCategoryStatus(
            Long adminUserId,
            Long categoryId,
            CategoryStatusUpdateRequest request
    ) {
        JobCategory category = jobCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Job category not found"));

        boolean previous = category.isActive();
        category.setActive(request.active());
        JobCategory saved = jobCategoryRepository.save(category);

        auditLogService.record(
                adminUserId,
                "CATEGORY_STATUS_CHANGED",
                "JOB_CATEGORY",
                saved.getId(),
                Map.of("previousActive", previous, "newActive", saved.isActive()),
                null
        );

        return jobMapper.toCategoryResponse(saved);
    }
}
