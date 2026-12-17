package com.example.hireflow.dto.admin;

public record AdminDashboardResponse(
        long totalUsers,
        long activeUsers,
        long suspendedUsers,
        long totalApplicants,
        long totalProviders,
        long totalCompanies,
        long pendingCompanies,
        long verifiedCompanies,
        long totalJobs,
        long publishedJobs,
        long pendingJobs,
        long closedJobs,
        long totalApplications,
        long openReports
) {
}
