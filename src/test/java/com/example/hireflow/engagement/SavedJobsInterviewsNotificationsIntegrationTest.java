package com.example.hireflow.engagement;

import com.example.hireflow.TestDatabaseCleanup;
import com.example.hireflow.entity.Company;
import com.example.hireflow.entity.Job;
import com.example.hireflow.entity.User;
import com.example.hireflow.entity.type.*;
import com.example.hireflow.repository.CompanyRepository;
import com.example.hireflow.repository.JobRepository;
import com.example.hireflow.repository.NotificationRepository;
import com.example.hireflow.repository.UserRepository;
import com.example.hireflow.service.NotificationDomainEvent;
import com.example.hireflow.service.NotificationService;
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

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class SavedJobsInterviewsNotificationsIntegrationTest {

    @Autowired private WebApplicationContext webApplicationContext;
    @Autowired @Qualifier("springSecurityFilterChain") private Filter springSecurityFilterChain;
    @Autowired private TestDatabaseCleanup databaseCleanup;
    @Autowired private UserRepository userRepository;
    @Autowired private CompanyRepository companyRepository;
    @Autowired private JobRepository jobRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private NotificationService notificationService;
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
    void savedJobsInterviewsAndDeduplicatedNotificationsWorkEndToEnd() throws Exception {
        User p1 = createUser("provider1@hireflow.test", "Pass1234!", RoleType.JOB_PROVIDER);
        User p2 = createUser("provider2@hireflow.test", "Pass1234!", RoleType.JOB_PROVIDER);
        User alice = createUser("alice@hireflow.test", "Pass1234!", RoleType.APPLICANT);
        User bob = createUser("bob@hireflow.test", "Pass1234!", RoleType.APPLICANT);

        Company c1 = createCompany(p1, "Acme Corp", "acme-corp");
        createCompany(p2, "Beta Corp", "beta-corp");

        Job publishedJob = createJob(c1, p1, "Platform Engineer", "platform-engineer",
                JobStatus.PUBLISHED, Instant.now().plus(10, ChronoUnit.DAYS));
        Job draftJob = createJob(c1, p1, "Hidden Draft", "hidden-draft",
                JobStatus.DRAFT, Instant.now().plus(10, ChronoUnit.DAYS));

        String p1Token = login("provider1@hireflow.test", "Pass1234!");
        String p2Token = login("provider2@hireflow.test", "Pass1234!");
        String aliceToken = login("alice@hireflow.test", "Pass1234!");
        String bobToken = login("bob@hireflow.test", "Pass1234!");

        // --- Saved Jobs ---
        // Cannot save draft job
        mockMvc.perform(put("/api/v1/applicants/me/saved-jobs/" + draftJob.getId())
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isBadRequest());

        // Provider cannot save jobs
        mockMvc.perform(put("/api/v1/applicants/me/saved-jobs/" + publishedJob.getId())
                        .header("Authorization", "Bearer " + p1Token))
                .andExpect(status().isForbidden());

        // Save twice (idempotent PUT, only 1 row)
        mockMvc.perform(put("/api/v1/applicants/me/saved-jobs/" + publishedJob.getId())
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.job.slug").value("platform-engineer"));

        mockMvc.perform(put("/api/v1/applicants/me/saved-jobs/" + publishedJob.getId())
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/applicants/me/saved-jobs")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));

        // Unsave
        mockMvc.perform(delete("/api/v1/applicants/me/saved-jobs/" + publishedJob.getId())
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/applicants/me/saved-jobs")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));

        // --- Application + Notifications + Interviews ---
        mockMvc.perform(multipart("/api/v1/applicants/me/resumes")
                        .file(new MockMultipartFile("file", "alice.pdf", "application/pdf", "%PDF-1.7\nAlice\n".getBytes()))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isCreated());

        MvcResult appRes = mockMvc.perform(post("/api/v1/applicants/me/applications")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + publishedJob.getId() + ",\"coverLetter\":\"Interested\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Number appId = JsonPath.read(appRes.getResponse().getContentAsString(), "$.id");

        // Status change notification
        mockMvc.perform(patch("/api/v1/provider/applications/" + appId + "/status")
                        .header("Authorization", "Bearer " + p1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INTERVIEW\",\"reason\":\"Moving to technical round\"}"))
                .andExpect(status().isOk());

        // Invalid interview window (end <= start) -> 400
        Instant start1 = Instant.now().plus(2, ChronoUnit.DAYS);
        mockMvc.perform(post("/api/v1/provider/applications/" + appId + "/interviews")
                        .header("Authorization", "Bearer " + p1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "interviewType": "ONLINE",
                                  "scheduledStart": "%s",
                                  "scheduledEnd": "%s",
                                  "timezone": "Asia/Dhaka",
                                  "meetingLocationOrLink": "https://meet.example.com/secret-room-1"
                                }
                                """.formatted(start1, start1.minus(30, ChronoUnit.MINUTES))))
                .andExpect(status().isBadRequest());

        // Schedule valid interview
        Instant end1 = start1.plus(45, ChronoUnit.MINUTES);
        MvcResult ivRes = mockMvc.perform(post("/api/v1/provider/applications/" + appId + "/interviews")
                        .header("Authorization", "Bearer " + p1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "interviewType": "ONLINE",
                                  "scheduledStart": "%s",
                                  "scheduledEnd": "%s",
                                  "timezone": "Asia/Dhaka",
                                  "meetingLocationOrLink": "https://meet.example.com/secret-room-1",
                                  "notes": "Bring system design examples"
                                }
                                """.formatted(start1, end1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.meetingLocationOrLink").value("https://meet.example.com/secret-room-1"))
                .andReturn();
        Number interviewId = JsonPath.read(ivRes.getResponse().getContentAsString(), "$.id");

        // Participant access control: Alice & P1 can read; Bob & P2 cannot see meeting link (404)
        mockMvc.perform(get("/api/v1/applicants/me/interviews/" + interviewId)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meetingLocationOrLink").value("https://meet.example.com/secret-room-1"));

        mockMvc.perform(get("/api/v1/applicants/me/interviews/" + interviewId)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/provider/interviews/" + interviewId)
                        .header("Authorization", "Bearer " + p2Token))
                .andExpect(status().isNotFound());

        // Reschedule then cancel interview -> triggers RESCHEDULED and CANCELLED notifications
        Instant start2 = Instant.now().plus(3, ChronoUnit.DAYS);
        mockMvc.perform(patch("/api/v1/provider/interviews/" + interviewId)
                        .header("Authorization", "Bearer " + p1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "RESCHEDULED",
                                  "scheduledStart": "%s",
                                  "scheduledEnd": "%s"
                                }
                                """.formatted(start2, start2.plus(1, ChronoUnit.HOURS))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESCHEDULED"));

        mockMvc.perform(patch("/api/v1/provider/interviews/" + interviewId)
                        .header("Authorization", "Bearer " + p1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CANCELLED\",\"notes\":\"Panel unavailable\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        // Alice inbox has 5 notifications:
        // APPLICATION_SUBMITTED, APPLICATION_STATUS_CHANGED, INTERVIEW_SCHEDULED, INTERVIEW_RESCHEDULED, INTERVIEW_CANCELLED
        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(5));

        MvcResult inboxRes = mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(5))
                .andReturn();
        Number firstNotifId = JsonPath.read(inboxRes.getResponse().getContentAsString(), "$.content[0].id");

        // Deduplication test: re-emitting event with existing dedupKey creates no duplicate
        long countBefore = notificationRepository.count();
        assertNull(notificationService.recordFromDomainEvent(new NotificationDomainEvent(
                alice.getId(),
                NotificationEventType.INTERVIEW_SCHEDULED,
                "Duplicate",
                "Should be deduplicated",
                "INTERVIEW",
                interviewId.longValue(),
                "iv-sched:" + interviewId,
                false
        )));
        assertEquals(countBefore, notificationRepository.count());

        // Provider 1 received NEW_APPLICATION_RECEIVED (1 unread)
        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header("Authorization", "Bearer " + p1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));

        // Bob cannot mark Alice's notification as read
        mockMvc.perform(patch("/api/v1/notifications/" + firstNotifId + "/read")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound());

        // Alice marks 1 read -> 4 unread, then marks all read -> 0 unread
        mockMvc.perform(patch("/api/v1/notifications/" + firstNotifId + "/read")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true));

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(4));

        mockMvc.perform(patch("/api/v1/notifications/read-all")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));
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
