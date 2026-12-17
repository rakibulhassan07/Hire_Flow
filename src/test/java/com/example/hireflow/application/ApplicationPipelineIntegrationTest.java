package com.example.hireflow.application;

import com.example.hireflow.TestDatabaseCleanup;
import com.example.hireflow.dto.application.ApplicationCreateRequest;
import com.example.hireflow.entity.Company;
import com.example.hireflow.entity.Job;
import com.example.hireflow.entity.User;
import com.example.hireflow.entity.type.*;
import com.example.hireflow.repository.*;
import com.example.hireflow.service.ApplicationService;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class ApplicationPipelineIntegrationTest {

    @Autowired private WebApplicationContext webApplicationContext;
    @Autowired @Qualifier("springSecurityFilterChain") private Filter springSecurityFilterChain;
    @Autowired private TestDatabaseCleanup databaseCleanup;
    @Autowired private UserRepository userRepository;
    @Autowired private CompanyRepository companyRepository;
    @Autowired private JobRepository jobRepository;
    @Autowired private ApplicationRepository applicationRepository;
    @Autowired private ApplicationService applicationService;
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
    void fullApplicationPipelineDuplicatePreventionResumeAccessAndNotesPrivacyWork() throws Exception {
        User p1 = createUser("p1@hireflow.test", "Pass1234!", RoleType.JOB_PROVIDER);
        User p2 = createUser("p2@hireflow.test", "Pass1234!", RoleType.JOB_PROVIDER);
        User alice = createUser("alice@hireflow.test", "Pass1234!", RoleType.APPLICANT);
        User bob = createUser("bob@hireflow.test", "Pass1234!", RoleType.APPLICANT);

        Company c1 = createCompany(p1, "Acme Corp", "acme-corp");
        createCompany(p2, "Other Corp", "other-corp");

        Job activeJob = createJob(c1, p1, "Backend Java Engineer", "backend-java-engineer",
                JobStatus.PUBLISHED, Instant.now().plus(7, ChronoUnit.DAYS));
        Job draftJob = createJob(c1, p1, "Draft Role", "draft-role",
                JobStatus.DRAFT, Instant.now().plus(7, ChronoUnit.DAYS));
        Job expiredJob = createJob(c1, p1, "Expired Role", "expired-role",
                JobStatus.PUBLISHED, Instant.now().minus(1, ChronoUnit.HOURS));

        String p1Token = login("p1@hireflow.test", "Pass1234!");
        String p2Token = login("p2@hireflow.test", "Pass1234!");
        String aliceToken = login("alice@hireflow.test", "Pass1234!");
        String bobToken = login("bob@hireflow.test", "Pass1234!");

        // Upload Alice and Bob resumes
        byte[] alicePdfBytes = "%PDF-1.7\nAlice Resume\n".getBytes(StandardCharsets.US_ASCII);
        MvcResult aliceResumeRes = mockMvc.perform(multipart("/api/v1/applicants/me/resumes")
                        .file(new MockMultipartFile("file", "alice_cv.pdf", "application/pdf", alicePdfBytes))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isCreated())
                .andReturn();
        Number aliceResumeId = JsonPath.read(aliceResumeRes.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(multipart("/api/v1/applicants/me/resumes")
                        .file(new MockMultipartFile("file", "bob_cv.pdf", "application/pdf", "%PDF-1.7\nBob\n".getBytes()))
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isCreated());

        // Provider 1 CANNOT download Alice's resume before she applies
        mockMvc.perform(get("/api/v1/resumes/" + aliceResumeId + "/download")
                        .header("Authorization", "Bearer " + p1Token))
                .andExpect(status().isForbidden());

        // Cannot apply to DRAFT or expired job
        mockMvc.perform(post("/api/v1/applicants/me/applications")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + draftJob.getId() + ",\"resumeId\":" + aliceResumeId + "}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/applicants/me/applications")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + expiredJob.getId() + ",\"resumeId\":" + aliceResumeId + "}"))
                .andExpect(status().isBadRequest());

        // Alice applies to activeJob -> 201
        MvcResult applyRes = mockMvc.perform(post("/api/v1/applicants/me/applications")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "jobId": %d,
                                  "resumeId": %d,
                                  "coverLetter": "Excited to join Acme Corp.",
                                  "screeningAnswers": {"noticePeriod": "2 weeks"}
                                }
                                """.formatted(activeJob.getId(), aliceResumeId.longValue())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.resumeFilenameSnapshot").value("alice_cv.pdf"))
                .andExpect(jsonPath("$.history.length()").value(1))
                .andExpect(jsonPath("$.providerInternalNotes").doesNotExist())
                .andReturn();
        Number aliceAppId = JsonPath.read(applyRes.getResponse().getContentAsString(), "$.id");

        // Duplicate application blocked -> 409
        mockMvc.perform(post("/api/v1/applicants/me/applications")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + activeJob.getId() + ",\"resumeId\":" + aliceResumeId + "}"))
                .andExpect(status().isConflict());

        // Provider 1 CAN now download Alice's attached resume, Provider 2 still gets 403
        mockMvc.perform(get("/api/v1/resumes/" + aliceResumeId + "/download")
                        .header("Authorization", "Bearer " + p1Token))
                .andExpect(status().isOk())
                .andExpect(content().bytes(alicePdfBytes));

        mockMvc.perform(get("/api/v1/resumes/" + aliceResumeId + "/download")
                        .header("Authorization", "Bearer " + p2Token))
                .andExpect(status().isForbidden());

        // Provider 1 adds internal notes and advances Alice through pipeline
        mockMvc.perform(patch("/api/v1/provider/applications/" + aliceAppId + "/notes")
                        .header("Authorization", "Bearer " + p1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"internalNotes\":\"Strong Java and Postgres background\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.providerInternalNotes").value("Strong Java and Postgres background"));

        mockMvc.perform(patch("/api/v1/provider/applications/" + aliceAppId + "/status")
                        .header("Authorization", "Bearer " + p1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"UNDER_REVIEW\",\"reason\":\"Initial screening passed\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNDER_REVIEW"));

        mockMvc.perform(patch("/api/v1/provider/applications/" + aliceAppId + "/status")
                        .header("Authorization", "Bearer " + p1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHORTLISTED\",\"reason\":\"Top 5 candidate\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.history.length()").value(3));

        // Invalid jump (SHORTLISTED -> HIRED skipping INTERVIEW/OFFERED) rejected -> 400
        mockMvc.perform(patch("/api/v1/provider/applications/" + aliceAppId + "/status")
                        .header("Authorization", "Bearer " + p1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"HIRED\"}"))
                .andExpect(status().isBadRequest());

        // Applicant view shows full history but NEVER leaks providerInternalNotes
        mockMvc.perform(get("/api/v1/applicants/me/applications/" + aliceAppId)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHORTLISTED"))
                .andExpect(jsonPath("$.history.length()").value(3))
                .andExpect(jsonPath("$.providerInternalNotes").doesNotExist());

        // Cross-user isolation: Bob cannot read Alice's application; Provider 2 cannot read/update Provider 1's job apps
        mockMvc.perform(get("/api/v1/applicants/me/applications/" + aliceAppId)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/provider/jobs/" + activeJob.getId() + "/applications")
                        .header("Authorization", "Bearer " + p2Token))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch("/api/v1/provider/applications/" + aliceAppId + "/status")
                        .header("Authorization", "Bearer " + p2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\"}"))
                .andExpect(status().isNotFound());

        // Concurrent submission check: Bob submitting simultaneously creates strictly 1 row
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch latch = new CountDownLatch(1);
        Callable<Boolean> submitTask = () -> {
            latch.await();
            try {
                applicationService.apply(bob.getId(), new ApplicationCreateRequest(
                        activeJob.getId(), null, "Concurrent test", Map.of()));
                return true;
            } catch (Exception ex) {
                return false;
            }
        };
        List<Future<Boolean>> results = List.of(pool.submit(submitTask), pool.submit(submitTask));
        latch.countDown();
        int successes = 0;
        for (Future<Boolean> f : results) {
            if (f.get(5, TimeUnit.SECONDS)) {
                successes++;
            }
        }
        pool.shutdown();
        assertEquals(1, successes);
        assertEquals(2L, applicationRepository.count());

        // Bob withdraws his application -> WITHDRAWN, and Provider 1 cannot mutate it afterward
        Long bobAppId = applicationRepository.findAllByApplicantUserId(bob.getId(),
                        org.springframework.data.domain.PageRequest.of(0, 10))
                .getContent().getFirst().getId();

        mockMvc.perform(post("/api/v1/applicants/me/applications/" + bobAppId + "/withdraw")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Accepted another offer\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("WITHDRAWN"))
                .andExpect(jsonPath("$.withdrawnAt").isNotEmpty());

        mockMvc.perform(patch("/api/v1/provider/applications/" + bobAppId + "/status")
                        .header("Authorization", "Bearer " + p1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"UNDER_REVIEW\"}"))
                .andExpect(status().isBadRequest());

        // Provider filter by status=SHORTLISTED returns only Alice
        mockMvc.perform(get("/api/v1/provider/jobs/" + activeJob.getId() + "/applications?status=SHORTLISTED")
                        .header("Authorization", "Bearer " + p1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].applicantUserId").value(alice.getId()));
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

    private Company createCompany(User owner, String name, String slug) {
        return companyRepository.save(Company.builder()
                .ownerUser(owner)
                .name(name)
                .slug(slug)
                .verificationStatus(VerificationStatus.VERIFIED)
                .build());
    }

    private Job createJob(Company company, User creator, String title, String slug, JobStatus status, Instant deadline) {
        return jobRepository.save(Job.builder()
                .company(company)
                .createdByUser(creator)
                .title(title)
                .slug(slug)
                .description("Job description")
                .employmentType(EmploymentType.FULL_TIME)
                .workplaceType(WorkplaceType.REMOTE)
                .location("Remote")
                .status(status)
                .applicationDeadline(deadline)
                .publishedAt(status == JobStatus.PUBLISHED ? Instant.now() : null)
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
