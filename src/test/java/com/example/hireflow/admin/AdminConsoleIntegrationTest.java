package com.example.hireflow.admin;

import com.example.hireflow.TestDatabaseCleanup;
import com.example.hireflow.entity.Company;
import com.example.hireflow.entity.Job;
import com.example.hireflow.entity.User;
import com.example.hireflow.entity.type.*;
import com.example.hireflow.repository.*;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class AdminConsoleIntegrationTest {

    @Autowired private WebApplicationContext webApplicationContext;
    @Autowired @Qualifier("springSecurityFilterChain") private Filter springSecurityFilterChain;
    @Autowired private TestDatabaseCleanup databaseCleanup;
    @Autowired private UserRepository userRepository;
    @Autowired private CompanyRepository companyRepository;
    @Autowired private JobRepository jobRepository;
    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private com.example.hireflow.service.AuditLogService auditLogService;
    @Autowired private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(webApplicationContext)
                .addFilters(springSecurityFilterChain)
                .build();
        databaseCleanup.resetAll();
    }

    @AfterEach
    void cleanUp() {
        databaseCleanup.resetAll();
    }

    @Test
    void adminConsoleRbacMetricsModerationReportsAndAuditLogsWork() throws Exception {
        User admin = createUser("admin@hireflow.test", "Pass1234!", RoleType.ADMIN);
        User provider = createUser("provider@hireflow.test", "Pass1234!", RoleType.JOB_PROVIDER);
        User applicant = createUser("applicant@hireflow.test", "Pass1234!", RoleType.APPLICANT);

        Company company = companyRepository.save(Company.builder()
                .ownerUser(provider)
                .name("Tech Labs")
                .slug("tech-labs")
                .verificationStatus(VerificationStatus.PENDING)
                .build());

        Job pendingJob = jobRepository.save(Job.builder()
                .company(company)
                .createdByUser(provider)
                .title("QA Automation Engineer")
                .slug("qa-automation-engineer")
                .description("QA role")
                .employmentType(EmploymentType.FULL_TIME)
                .workplaceType(WorkplaceType.HYBRID)
                .location("Dhaka")
                .status(JobStatus.PENDING_REVIEW)
                .applicationDeadline(Instant.now().plus(10, ChronoUnit.DAYS))
                .build());

        String adminToken = login("admin@hireflow.test", "Pass1234!");
        String providerToken = login("provider@hireflow.test", "Pass1234!");
        String applicantToken = login("applicant@hireflow.test", "Pass1234!");

        // Strict 403 for non-admin roles across all /api/v1/admin/** endpoints
        for (String nonAdminToken : new String[]{applicantToken, providerToken}) {
            mockMvc.perform(get("/api/v1/admin/dashboard").header("Authorization", "Bearer " + nonAdminToken))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/v1/admin/users").header("Authorization", "Bearer " + nonAdminToken))
                    .andExpect(status().isForbidden());
            mockMvc.perform(patch("/api/v1/admin/users/" + applicant.getId() + "/status")
                            .header("Authorization", "Bearer " + nonAdminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"accountStatus\":\"SUSPENDED\"}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/v1/admin/reports").header("Authorization", "Bearer " + nonAdminToken))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/v1/admin/audit-logs").header("Authorization", "Bearer " + nonAdminToken))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/v1/admin/companies").header("Authorization", "Bearer " + nonAdminToken))
                    .andExpect(status().isForbidden());
            mockMvc.perform(delete("/api/v1/admin/audit-logs/1").header("Authorization", "Bearer " + nonAdminToken))
                    .andExpect(status().isForbidden());
            mockMvc.perform(delete("/api/v1/admin/audit-logs/cleanup").header("Authorization", "Bearer " + nonAdminToken))
                    .andExpect(status().isForbidden());
        }

        // Applicant submits abuse report against pendingJob; non-existent target returns 404
        mockMvc.perform(post("/api/v1/reports")
                        .header("Authorization", "Bearer " + applicantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetType\":\"JOB\",\"targetId\":999999,\"reason\":\"Fake\"}"))
                .andExpect(status().isNotFound());

        MvcResult reportRes = mockMvc.perform(post("/api/v1/reports")
                        .header("Authorization", "Bearer " + applicantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "targetType": "JOB",
                                  "targetId": %d,
                                  "reason": "Suspicious salary claim",
                                  "details": "Please verify posting authenticity."
                                }
                                """.formatted(pendingJob.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn();
        Number reportId = JsonPath.read(reportRes.getResponse().getContentAsString(), "$.id");

        // Admin checks real dashboard counts
        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").value(3))
                .andExpect(jsonPath("$.activeUsers").value(3))
                .andExpect(jsonPath("$.totalApplicants").value(1))
                .andExpect(jsonPath("$.totalProviders").value(1))
                .andExpect(jsonPath("$.pendingCompanies").value(1))
                .andExpect(jsonPath("$.pendingJobs").value(1))
                .andExpect(jsonPath("$.openReports").value(1));

        // Admin filters users by role and keyword
        mockMvc.perform(get("/api/v1/admin/users?role=JOB_PROVIDER&keyword=provider")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].email").value("provider@hireflow.test"));

        // Admin cannot suspend themselves
        mockMvc.perform(patch("/api/v1/admin/users/" + admin.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountStatus\":\"SUSPENDED\"}"))
                .andExpect(status().isBadRequest());

        // Admin can list all companies regardless of status or filter by status
        mockMvc.perform(get("/api/v1/admin/companies")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].verificationStatus").value("PENDING"));

        // Admin verifies company, moderates job, creates & toggles category, resolves report, and suspends applicant
        mockMvc.perform(patch("/api/v1/admin/companies/" + company.getId() + "/verification")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"VERIFIED\",\"notes\":\"Verified via registry\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/admin/jobs/" + pendingJob.getId() + "/moderation")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PUBLISHED\",\"moderationNote\":\"Verified posting\"}"))
                .andExpect(status().isOk());

        MvcResult catRes = mockMvc.perform(post("/api/v1/admin/jobs/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Quality Assurance\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Number categoryId = JsonPath.read(catRes.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(patch("/api/v1/admin/jobs/categories/" + categoryId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(get("/api/v1/admin/reports?status=OPEN")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));

        mockMvc.perform(patch("/api/v1/admin/reports/" + reportId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DISMISSED\",\"resolutionNote\":\"Job verified authentic\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISMISSED"));

        mockMvc.perform(patch("/api/v1/admin/users/" + applicant.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountStatus\":\"SUSPENDED\",\"reason\":\"Policy violation\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountStatus").value("SUSPENDED"));

        // Suspended applicant's JWT is revoked immediately
        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + applicantToken))
                .andExpect(status().isUnauthorized());

        // Audit logs captured all 6 actions
        MvcResult logsRes = mockMvc.perform(get("/api/v1/admin/audit-logs")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(6))
                .andReturn();

        mockMvc.perform(get("/api/v1/admin/audit-logs?targetType=USER&targetId=" + applicant.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].action").value("USER_STATUS_CHANGED"));

        Number firstLogId = JsonPath.read(logsRes.getResponse().getContentAsString(), "$.content[0].id");

        // Admin can delete an individual audit log
        mockMvc.perform(delete("/api/v1/admin/audit-logs/" + firstLogId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // Admin can prune keeping only latest 2 logs
        mockMvc.perform(delete("/api/v1/admin/audit-logs/cleanup?keepLatest=2")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deletedCount").value(3));

        mockMvc.perform(get("/api/v1/admin/audit-logs")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2));

        // Automatic 10-day retention removes expired audit logs while keeping recent ones
        com.example.hireflow.entity.AuditLog expiredLog = com.example.hireflow.entity.AuditLog.builder()
                .actorUser(admin)
                .actorRole(RoleType.ADMIN)
                .action("OLD_ACTION")
                .targetType("SYSTEM")
                .targetId(1L)
                .createdAt(Instant.now().minus(11, ChronoUnit.DAYS))
                .build();
        auditLogRepository.saveAndFlush(expiredLog);
        auditLogService.purgeExpiredAuditLogs();

        mockMvc.perform(get("/api/v1/admin/audit-logs")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2));
    }

    private User createUser(String email, String password, RoleType role) {
        return userRepository.save(User.builder()
                .email(email)
                .password(passwordEncoder.encode(password))
                .firstName("Test")
                .lastName(role.name())
                .role(role)
                .accountStatus(AccountStatus.ACTIVE)
                .emailVerified(true)
                .tokenVersion(0)
                .build());
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }
}
