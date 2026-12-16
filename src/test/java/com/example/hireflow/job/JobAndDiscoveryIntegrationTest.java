package com.example.hireflow.job;

import com.example.hireflow.TestDatabaseCleanup;
import com.example.hireflow.entity.Company;
import com.example.hireflow.entity.Job;
import com.example.hireflow.entity.User;
import com.example.hireflow.entity.type.AccountStatus;
import com.example.hireflow.entity.type.RoleType;
import com.example.hireflow.entity.type.VerificationStatus;
import com.example.hireflow.repository.CompanyRepository;
import com.example.hireflow.repository.JobRepository;
import com.example.hireflow.repository.UserRepository;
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
class JobAndDiscoveryIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter springSecurityFilterChain;

    @Autowired
    private TestDatabaseCleanup databaseCleanup;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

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
    void providerJobLifecycleModerationPublicSearchAndOwnershipWork() throws Exception {
        User p1 = createUser("verified-co@hireflow.test", "Pass1234!", RoleType.JOB_PROVIDER);
        User p2 = createUser("unverified-co@hireflow.test", "Pass1234!", RoleType.JOB_PROVIDER);
        createUser("admin@hireflow.test", "Pass1234!", RoleType.ADMIN);
        createUser("applicant@hireflow.test", "Pass1234!", RoleType.APPLICANT);

        createCompany(p1, "Verified Tech", "verified-tech", VerificationStatus.VERIFIED);
        createCompany(p2, "New Startup", "new-startup", VerificationStatus.UNVERIFIED);

        String p1Token = login("verified-co@hireflow.test", "Pass1234!");
        String p2Token = login("unverified-co@hireflow.test", "Pass1234!");
        String adminToken = login("admin@hireflow.test", "Pass1234!");
        String applicantToken = login("applicant@hireflow.test", "Pass1234!");

        // Admin creates job category
        MvcResult catRes = mockMvc.perform(post("/api/v1/admin/jobs/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Software Engineering\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("software-engineering"))
                .andReturn();
        Number categoryId = JsonPath.read(catRes.getResponse().getContentAsString(), "$.id");

        // Applicant cannot create jobs
        mockMvc.perform(post("/api/v1/provider/jobs")
                        .header("Authorization", "Bearer " + applicantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Dev\",\"description\":\"Desc\",\"employmentType\":\"FULL_TIME\",\"workplaceType\":\"REMOTE\",\"location\":\"Remote\"}"))
                .andExpect(status().isForbidden());

        // Verified provider creates DRAFT job with hidden salary
        String deadline = Instant.now().plus(14, ChronoUnit.DAYS).toString();
        MvcResult j1Res = mockMvc.perform(post("/api/v1/provider/jobs")
                        .header("Authorization", "Bearer " + p1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Senior Spring Boot Engineer",
                                  "categoryId": %d,
                                  "description": "Build distributed recruitment APIs with Spring Boot and PostgreSQL.",
                                  "employmentType": "FULL_TIME",
                                  "workplaceType": "HYBRID",
                                  "minExperienceYears": 3,
                                  "maxExperienceYears": 7,
                                  "salaryMin": 120000.00,
                                  "salaryMax": 180000.00,
                                  "salaryCurrency": "BDT",
                                  "salaryVisible": false,
                                  "location": "Dhaka",
                                  "vacancies": 2,
                                  "applicationDeadline": "%s",
                                  "skills": ["Java", "Spring Boot", "PostgreSQL"]
                                }
                                """.formatted(categoryId.longValue(), deadline)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.skills.length()").value(3))
                .andReturn();
        Number j1Id = JsonPath.read(j1Res.getResponse().getContentAsString(), "$.id");
        String j1Slug = JsonPath.read(j1Res.getResponse().getContentAsString(), "$.slug");

        // Draft job is NOT visible publicly
        mockMvc.perform(get("/api/v1/jobs/" + j1Slug))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));

        // Verified provider publishes directly -> PUBLISHED
        mockMvc.perform(post("/api/v1/provider/jobs/" + j1Id + "/publish")
                        .header("Authorization", "Bearer " + p1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        // Public detail masks salary when salaryVisible = false and hides moderationNote
        mockMvc.perform(get("/api/v1/jobs/" + j1Slug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.salaryVisible").value(false))
                .andExpect(jsonPath("$.salaryMin").doesNotExist())
                .andExpect(jsonPath("$.salaryMax").doesNotExist())
                .andExpect(jsonPath("$.companyVerified").value(true))
                .andExpect(jsonPath("$.moderationNote").doesNotExist());

        // Unverified provider creates job -> publish routes to PENDING_REVIEW until Admin approves
        MvcResult j2Res = mockMvc.perform(post("/api/v1/provider/jobs")
                        .header("Authorization", "Bearer " + p2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Remote React Developer",
                                  "categoryId": %d,
                                  "description": "Build accessible React TypeScript UIs.",
                                  "employmentType": "FULL_TIME",
                                  "workplaceType": "REMOTE",
                                  "minExperienceYears": 1,
                                  "maxExperienceYears": 4,
                                  "salaryMin": 80000.00,
                                  "salaryMax": 110000.00,
                                  "salaryVisible": true,
                                  "location": "Remote",
                                  "applicationDeadline": "%s",
                                  "skills": ["React", "TypeScript"]
                                }
                                """.formatted(categoryId.longValue(), deadline)))
                .andExpect(status().isCreated())
                .andReturn();
        Number j2Id = JsonPath.read(j2Res.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(post("/api/v1/provider/jobs/" + j2Id + "/publish")
                        .header("Authorization", "Bearer " + p2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"));

        // Admin views pending queue and approves j2
        mockMvc.perform(get("/api/v1/admin/jobs/pending")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));

        mockMvc.perform(patch("/api/v1/admin/jobs/" + j2Id + "/moderation")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PUBLISHED\",\"moderationNote\":\"Approved\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        // Combined public search & filter checks:
        // 1. Both published jobs visible
        mockMvc.perform(get("/api/v1/jobs?size=100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.page.size").value(50)); // capped at 50

        // 2. Filter by workplaceType=REMOTE & skill=React
        mockMvc.perform(get("/api/v1/jobs?workplaceType=REMOTE&skill=React&categorySlug=software-engineering"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Remote React Developer"))
                .andExpect(jsonPath("$.content[0].salaryMin").value(80000.00));

        // 3. minSalary filter excludes salaryVisible=false job
        mockMvc.perform(get("/api/v1/jobs?minSalary=50000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Remote React Developer"));

        // 4. Unsupported sort field rejected with 400
        mockMvc.perform(get("/api/v1/jobs?sortBy=company.ownerUser.password"))
                .andExpect(status().isBadRequest());

        // 5. Public taxonomy endpoints work
        mockMvc.perform(get("/api/v1/jobs/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/v1/jobs/skills"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5));

        // Cross-provider ownership: Provider 2 cannot pause or edit Provider 1's job
        mockMvc.perform(post("/api/v1/provider/jobs/" + j1Id + "/pause")
                        .header("Authorization", "Bearer " + p2Token))
                .andExpect(status().isNotFound());

        // Expired job disappears from public search & detail
        Job j2Entity = jobRepository.findById(j2Id.longValue()).orElseThrow();
        j2Entity.setApplicationDeadline(Instant.now().minus(1, ChronoUnit.HOURS));
        jobRepository.save(j2Entity);

        mockMvc.perform(get("/api/v1/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].slug").value(j1Slug));

        // Pause and close lifecycle
        mockMvc.perform(post("/api/v1/provider/jobs/" + j1Id + "/pause")
                        .header("Authorization", "Bearer " + p1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAUSED"));

        mockMvc.perform(post("/api/v1/provider/jobs/" + j1Id + "/close")
                        .header("Authorization", "Bearer " + p1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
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

    private Company createCompany(User owner, String name, String slug, VerificationStatus status) {
        return companyRepository.save(Company.builder()
                .ownerUser(owner)
                .name(name)
                .slug(slug)
                .verificationStatus(status)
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
