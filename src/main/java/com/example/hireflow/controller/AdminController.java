package com.example.hireflow.controller;

import com.example.hireflow.dto.admin.*;
import com.example.hireflow.dto.job.JobCategoryResponse;
import com.example.hireflow.dto.user.UserResponse;
import com.example.hireflow.entity.type.AccountStatus;
import com.example.hireflow.entity.type.ReportStatus;
import com.example.hireflow.entity.type.RoleType;
import com.example.hireflow.security.CustomUserDetails;
import com.example.hireflow.service.AdminService;
import com.example.hireflow.service.AuditLogService;
import com.example.hireflow.service.ReportService;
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
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final ReportService reportService;
    private final AuditLogService auditLogService;

    @GetMapping("/dashboard")
    public ResponseEntity<AdminDashboardResponse> getDashboard() {
        return ResponseEntity.ok(adminService.getDashboardMetrics());
    }

    @GetMapping("/users")
    public ResponseEntity<Page<UserResponse>> listUsers(
            @RequestParam(required = false) RoleType role,
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(required = false) String keyword,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(adminService.listUsers(role, status, keyword, pageable));
    }

    @PatchMapping("/users/{userId}/status")
    public ResponseEntity<UserResponse> updateUserStatus(
            Authentication authentication,
            @PathVariable Long userId,
            @Valid @RequestBody AdminUserStatusUpdateRequest request
    ) {
        return ResponseEntity.ok(adminService.updateUserStatus(getUserId(authentication), userId, request));
    }

    @PatchMapping("/jobs/categories/{categoryId}/status")
    public ResponseEntity<JobCategoryResponse> updateCategoryStatus(
            Authentication authentication,
            @PathVariable Long categoryId,
            @Valid @RequestBody CategoryStatusUpdateRequest request
    ) {
        return ResponseEntity.ok(adminService.updateCategoryStatus(getUserId(authentication), categoryId, request));
    }

    @GetMapping("/reports")
    public ResponseEntity<Page<ReportResponse>> listReports(
            @RequestParam(required = false) ReportStatus status,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(reportService.listReports(status, pageable));
    }

    @PatchMapping("/reports/{reportId}")
    public ResponseEntity<ReportResponse> resolveReport(
            Authentication authentication,
            @PathVariable Long reportId,
            @Valid @RequestBody ReportResolutionRequest request
    ) {
        return ResponseEntity.ok(reportService.resolveReport(getUserId(authentication), reportId, request));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<Page<AuditLogResponse>> listAuditLogs(
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) Long targetId,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(auditLogService.listAuditLogs(targetType, targetId, pageable));
    }

    @DeleteMapping("/audit-logs/{logId}")
    public ResponseEntity<Void> deleteAuditLog(@PathVariable Long logId) {
        auditLogService.deleteAuditLog(logId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/audit-logs/cleanup")
    public ResponseEntity<AuditLogCleanupResponse> cleanupAuditLogs(
            @RequestParam(required = false) Integer olderThanDays,
            @RequestParam(required = false) Integer keepLatest
    ) {
        Integer effectiveDays = (olderThanDays == null && keepLatest == null)
                ? Integer.valueOf(10)
                : olderThanDays;
        return ResponseEntity.ok(auditLogService.cleanupAuditLogs(effectiveDays, keepLatest));
    }

    private Long getUserId(Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        return userDetails.getUserId();
    }
}
