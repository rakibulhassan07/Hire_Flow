package com.example.hireflow.applicant;

import com.example.hireflow.entity.User;
import com.example.hireflow.entity.type.AccountStatus;
import com.example.hireflow.entity.type.RoleType;
import com.example.hireflow.repository.*;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.Filter;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class ApplicantProfileAndResumeIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter springSecurityFilterChain;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ApplicantProfileRepository profileRepository;

    @Autowired
    private ApplicantEducationRepository educationRepository;

    @Autowired
    private ApplicantExperienceRepository experienceRepository;

    @Autowired
    private ApplicantSkillRepository skillRepository;

    @Autowired
    private ApplicantCertificationRepository certificationRepository;

    @Autowired
    private ResumeRepository resumeRepository;

    @Autowired
    private EmailVerificationTokenRepository emailVerificationTokenRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(webApplicationContext)
                .addFilters(springSecurityFilterChain)
                .build();

        certificationRepository.deleteAll();
        skillRepository.deleteAll();
        experienceRepository.deleteAll();
        educationRepository.deleteAll();
        resumeRepository.deleteAll();
        profileRepository.deleteAll();
        passwordResetTokenRepository.deleteAll();
        emailVerificationTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void structuredProfileSectionsAndCompletenessScoreAndOwnershipWork() throws Exception {
        createUser("alice@hireflow.test", "Pass1234!", RoleType.APPLICANT);
        createUser("bob@hireflow.test", "Pass1234!", RoleType.APPLICANT);
        createUser("employer@hireflow.test", "Pass1234!", RoleType.JOB_PROVIDER);
        createUser("admin@hireflow.test", "Pass1234!", RoleType.ADMIN);

        String aliceToken = login("alice@hireflow.test", "Pass1234!");
        String bobToken = login("bob@hireflow.test", "Pass1234!");
        String providerToken = login("employer@hireflow.test", "Pass1234!");
        String adminToken = login("admin@hireflow.test", "Pass1234!");

        // Create profile with base fields -> 15 (headline) + 15 (summary>=30) + 10 (location) + 10 (salary+avail) + 10 (github) = 60
        mockMvc.perform(post("/api/v1/applicants/me/profile")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "headline": "Senior Java Backend Engineer",
                                  "summary": "Experienced Spring Boot and PostgreSQL engineer building scalable APIs.",
                                  "location": "Dhaka, Bangladesh",
                                  "expectedSalary": 120000.00,
                                  "yearsOfExperience": 5,
                                  "availability": "IMMEDIATELY_AVAILABLE",
                                  "githubUrl": "https://github.com/alice"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.completenessScore").value(60));

        // Invalid education end date before start date -> 400
        mockMvc.perform(post("/api/v1/applicants/me/profile/educations")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "institution": "BUET",
                                  "degree": "BSc in CSE",
                                  "startDate": "2020-01-01",
                                  "endDate": "2018-01-01"
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Add valid education (+15 -> 75)
        MvcResult eduRes = mockMvc.perform(post("/api/v1/applicants/me/profile/educations")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "institution": "BUET",
                                  "degree": "BSc in CSE",
                                  "startDate": "2016-01-01",
                                  "endDate": "2020-01-01"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Number eduId = JsonPath.read(eduRes.getResponse().getContentAsString(), "$.id");

        // Add valid experience (+10 -> 85)
        mockMvc.perform(post("/api/v1/applicants/me/profile/experiences")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "companyName": "Tech Corp",
                                  "jobTitle": "Backend Engineer",
                                  "startDate": "2021-02-01",
                                  "isCurrent": true
                                }
                                """))
                .andExpect(status().isCreated());

        // Add skill (+10 -> 95) and reject duplicate skill case-insensitively (409)
        mockMvc.perform(post("/api/v1/applicants/me/profile/skills")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "skillName": "Java",
                                  "proficiencyLevel": "EXPERT",
                                  "yearsOfExperience": 5
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/applicants/me/profile/skills")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "skillName": "java",
                                  "proficiencyLevel": "ADVANCED"
                                }
                                """))
                .andExpect(status().isConflict());

        // Add certification
        mockMvc.perform(post("/api/v1/applicants/me/profile/certifications")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "AWS Certified Developer",
                                  "issuingOrganization": "Amazon Web Services",
                                  "issueDate": "2024-05-01"
                                }
                                """))
                .andExpect(status().isCreated());

        // Upload valid PDF resume (+5 -> 100) and verify storageKey is never leaked in JSON
        byte[] pdfBytes = "%PDF-1.7\nAlice Resume Content\n".getBytes(StandardCharsets.US_ASCII);
        MockMultipartFile pdf = new MockMultipartFile("file", "alice_cv.pdf", "application/pdf", pdfBytes);

        MvcResult resumeRes = mockMvc.perform(multipart("/api/v1/applicants/me/resumes")
                        .file(pdf)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.originalFilename").value("alice_cv.pdf"))
                .andExpect(jsonPath("$.isDefault").value(true))
                .andExpect(jsonPath("$.storageKey").doesNotExist())
                .andReturn();
        Number resumeId = JsonPath.read(resumeRes.getResponse().getContentAsString(), "$.id");

        // Verify GET profile returns 100 completeness + all structured sections
        mockMvc.perform(get("/api/v1/applicants/me/profile")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completenessScore").value(100))
                .andExpect(jsonPath("$.educations.length()").value(1))
                .andExpect(jsonPath("$.experiences.length()").value(1))
                .andExpect(jsonPath("$.skills.length()").value(1))
                .andExpect(jsonPath("$.certifications.length()").value(1));

        // Resume download access control:
        // 1. Owner can download
        mockMvc.perform(get("/api/v1/resumes/" + resumeId + "/download")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(pdfBytes));

        // 2. Admin can download (support)
        mockMvc.perform(get("/api/v1/resumes/" + resumeId + "/download")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // 3. Another applicant (Bob) gets 403
        mockMvc.perform(get("/api/v1/resumes/" + resumeId + "/download")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden());

        // 4. Job provider without an application relationship gets 403
        mockMvc.perform(get("/api/v1/resumes/" + resumeId + "/download")
                        .header("Authorization", "Bearer " + providerToken))
                .andExpect(status().isForbidden());

        // Cross-user section mutation isolation: Bob cannot delete Alice's education or resume
        mockMvc.perform(delete("/api/v1/applicants/me/profile/educations/" + eduId)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/applicants/me/resumes/" + resumeId)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound());

        // Soft-delete profile then reactivate
        mockMvc.perform(delete("/api/v1/applicants/me/profile")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/applicants/me/profile")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/applicants/me/profile")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"headline\":\"Reactivated Engineer\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.headline").value("Reactivated Engineer"));
    }

    private void createUser(String email, String password, RoleType role) {
        userRepository.save(User.builder()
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
