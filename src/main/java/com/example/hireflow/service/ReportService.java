package com.example.hireflow.service;

import com.example.hireflow.dto.admin.ReportCreateRequest;
import com.example.hireflow.dto.admin.ReportResolutionRequest;
import com.example.hireflow.dto.admin.ReportResponse;
import com.example.hireflow.entity.Report;
import com.example.hireflow.entity.User;
import com.example.hireflow.entity.type.ReportStatus;
import com.example.hireflow.entity.type.ReportTargetType;
import com.example.hireflow.entity.type.RoleType;
import com.example.hireflow.exception.BadRequestException;
import com.example.hireflow.exception.ResourceNotFoundException;
import com.example.hireflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class ReportService {

    private static final int MAX_PAGE_SIZE = 50;

    private final ReportRepository reportRepository;
    private final UserRepository userRepository;
    private final JobRepository jobRepository;
    private final CompanyRepository companyRepository;
    private final AuditLogService auditLogService;

    public ReportResponse submitReport(Long reporterUserId, ReportCreateRequest request) {
        User reporter = userRepository.findById(reporterUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        validateTargetExists(request.targetType(), request.targetId());

        Report report = Report.builder()
                .reporterUser(reporter)
                .targetType(request.targetType())
                .targetId(request.targetId())
                .reason(request.reason().trim())
                .details(trimOrNull(request.details()))
                .status(ReportStatus.OPEN)
                .build();

        return toResponse(reportRepository.save(report));
    }

    @Transactional(readOnly = true)
    public Page<ReportResponse> listReports(ReportStatus status, Pageable pageable) {
        Pageable bounded = PageRequest.of(
                Math.max(pageable.getPageNumber(), 0),
                Math.min(Math.max(pageable.getPageSize(), 1), MAX_PAGE_SIZE)
        );
        Page<Report> page = (status != null)
                ? reportRepository.findAllByStatusOrderByCreatedAtDesc(status, bounded)
                : reportRepository.findAllByOrderByCreatedAtDesc(bounded);
        return page.map(this::toResponse);
    }

    public ReportResponse resolveReport(Long adminUserId, Long reportId, ReportResolutionRequest request) {
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found"));
        if (admin.getRole() != RoleType.ADMIN) {
            throw new BadRequestException("Only admins can resolve reports");
        }

        if (request.status() == ReportStatus.OPEN) {
            throw new BadRequestException("Report status cannot be reverted to OPEN");
        }

        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found"));

        ReportStatus previousStatus = report.getStatus();
        report.setStatus(request.status());
        report.setResolutionNote(trimOrNull(request.resolutionNote()));
        report.setResolvedBy(admin);
        if (request.status() == ReportStatus.RESOLVED || request.status() == ReportStatus.DISMISSED) {
            report.setResolvedAt(Instant.now());
        }

        Report saved = reportRepository.save(report);

        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("previousStatus", previousStatus.name());
        meta.put("newStatus", request.status().name());
        meta.put("targetType", saved.getTargetType().name());
        meta.put("targetId", saved.getTargetId());
        if (saved.getResolutionNote() != null) {
            meta.put("resolutionNote", saved.getResolutionNote());
        }
        auditLogService.record(adminUserId, "REPORT_REVIEWED", "REPORT", saved.getId(), meta, null);

        return toResponse(saved);
    }

    private void validateTargetExists(ReportTargetType targetType, Long targetId) {
        boolean exists = switch (targetType) {
            case JOB -> jobRepository.findByIdAndDeletedAtIsNull(targetId).isPresent();
            case COMPANY -> companyRepository.findByIdAndDeletedAtIsNull(targetId).isPresent();
            case USER -> userRepository.existsById(targetId);
        };
        if (!exists) {
            throw new ResourceNotFoundException("Reported " + targetType + " target not found");
        }
    }

    private ReportResponse toResponse(Report report) {
        return new ReportResponse(
                report.getId(),
                report.getReporterUser().getId(),
                report.getReporterUser().getEmail(),
                report.getTargetType(),
                report.getTargetId(),
                report.getReason(),
                report.getDetails(),
                report.getStatus(),
                report.getResolvedBy() != null ? report.getResolvedBy().getId() : null,
                report.getResolutionNote(),
                report.getCreatedAt(),
                report.getResolvedAt()
        );
    }

    private String trimOrNull(String value) {
        return value != null && !value.isBlank() ? value.trim() : null;
    }
}
