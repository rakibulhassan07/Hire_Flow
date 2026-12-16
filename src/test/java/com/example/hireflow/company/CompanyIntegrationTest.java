package com.example.hireflow.company;

import com.example.hireflow.TestDatabaseCleanup;
import com.example.hireflow.entity.User;
import com.example.hireflow.entity.type.AccountStatus;
import com.example.hireflow.entity.type.RoleType;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class CompanyIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter springSecurityFilterChain;

    @Autowired
    private CompanyVerificationRepository verificationRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TestDatabaseCleanup databaseCleanup;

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
    void providerCompanyLifecycleOwnershipAndAdminVerificationWork() throws Exception {
        createUser("provider1@hireflow.test", "Pass1234!", RoleType.JOB_PROVIDER);
        createUser("provider2@hireflow.test", "Pass1234!", RoleType.JOB_PROVIDER);
        createUser("applicant@hireflow.test", "Pass1234!", RoleType.APPLICANT);
        createUser("admin@hireflow.test", "Pass1234!", RoleType.ADMIN);

        String p1Token = login("provider1@hireflow.test", "Pass1234!");
        String p2Token = login("provider2@hireflow.test", "Pass1234!");
        String applicantToken = login("applicant@hireflow.test", "Pass1234!");
        String adminToken = login("admin@hireflow.test", "Pass1234!");

        // Applicant cannot create a company
        mockMvc.perform(post("/api/v1/provider/companies")
                        .header("Authorization", "Bearer " + applicantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Unauthorized Co\"}"))
                .andExpect(status().isForbidden());

        // Provider 1 creates a company -> UNVERIFIED + generated slug
        MvcResult createRes = mockMvc.perform(post("/api/v1/provider/companies")
                        .header("Authorization", "Bearer " + p1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "HireFlow Tech Ltd",
                                  "description": "Building modern recruitment software.",
                                  "industry": "Software",
                                  "companySize": "51-200",
                                  "website": "https://hireflow.example.com",
                                  "headquarters": "Dhaka",
                                  "contactEmail": "jobs@hireflow.example.com"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("hireflow-tech-ltd"))
                .andExpect(jsonPath("$.verificationStatus").value("UNVERIFIED"))
                .andReturn();
        Number companyId = JsonPath.read(createRes.getResponse().getContentAsString(), "$.id");
        String slug = JsonPath.read(createRes.getResponse().getContentAsString(), "$.slug");

        // 1:1 constraint: Provider 1 cannot create a second company
        mockMvc.perform(post("/api/v1/provider/companies")
                        .header("Authorization", "Bearer " + p1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Second Company\"}"))
                .andExpect(status().isConflict());

        // Provider 2 creating same-named company gets unique slug suffix "-2"
        mockMvc.perform(post("/api/v1/provider/companies")
                        .header("Authorization", "Bearer " + p2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"HireFlow Tech Ltd\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("hireflow-tech-ltd-2"));

        // Provider 2 cannot update or submit Provider 1's company
        mockMvc.perform(put("/api/v1/provider/companies/" + companyId)
                        .header("Authorization", "Bearer " + p2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hijacked Name\"}"))
                .andExpect(status().isNotFound());

        // Public company endpoint works without auth and never marks unverified company as verified
        mockMvc.perform(get("/api/v1/companies/" + slug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("UNVERIFIED"))
                .andExpect(jsonPath("$.verified").value(false))
                .andExpect(jsonPath("$.ownerUserId").doesNotExist())
                .andExpect(jsonPath("$.logoStorageKey").doesNotExist());

        // Upload valid PNG logo and verify public logo endpoint streams it
        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00};
        MockMultipartFile logo = new MockMultipartFile("file", "brand.png", "image/png", pngBytes);
        mockMvc.perform(multipart("/api/v1/provider/companies/" + companyId + "/logo")
                        .file(logo)
                        .header("Authorization", "Bearer " + p1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.logoUrl").value("/api/v1/companies/" + slug + "/logo"));

        mockMvc.perform(get("/api/v1/companies/" + slug + "/logo"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(pngBytes));

        // Submit for verification -> PENDING
        mockMvc.perform(post("/api/v1/provider/companies/" + companyId + "/submit-verification")
                        .header("Authorization", "Bearer " + p1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notes\":\"Trade license submitted\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("PENDING"));

        // Non-admin cannot access admin pending queue or verify company
        mockMvc.perform(get("/api/v1/admin/companies/pending")
                        .header("Authorization", "Bearer " + p1Token))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/v1/admin/companies/" + companyId + "/verification")
                        .header("Authorization", "Bearer " + p1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"VERIFIED\"}"))
                .andExpect(status().isForbidden());

        // Admin sees pending company, rejects first (requires notes), provider resubmits, admin verifies
        mockMvc.perform(get("/api/v1/admin/companies/pending")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));

        mockMvc.perform(patch("/api/v1/admin/companies/" + companyId + "/verification")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/v1/admin/companies/" + companyId + "/verification")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\",\"notes\":\"Missing registration number\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason").value("Missing registration number"));

        // Public response never exposes internal rejectionReason
        mockMvc.perform(get("/api/v1/companies/" + slug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("REJECTED"))
                .andExpect(jsonPath("$.verified").value(false))
                .andExpect(jsonPath("$.rejectionReason").doesNotExist());

        mockMvc.perform(post("/api/v1/provider/companies/" + companyId + "/submit-verification")
                        .header("Authorization", "Bearer " + p1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notes\":\"Updated registration info\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("PENDING"));

        mockMvc.perform(patch("/api/v1/admin/companies/" + companyId + "/verification")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"VERIFIED\",\"notes\":\"Approved\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("VERIFIED"));

        // Audit history recorded all transitions (4 entries: PENDING -> REJECTED -> PENDING -> VERIFIED)
        mockMvc.perform(get("/api/v1/provider/companies/" + companyId + "/verifications")
                        .header("Authorization", "Bearer " + p1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));

        // Public company now shows verified = true
        mockMvc.perform(get("/api/v1/companies/" + slug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(true));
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
