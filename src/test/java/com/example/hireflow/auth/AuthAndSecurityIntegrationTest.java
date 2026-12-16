package com.example.hireflow.auth;

import com.example.hireflow.TestDatabaseCleanup;
import com.example.hireflow.entity.User;
import com.example.hireflow.entity.type.AccountStatus;
import com.example.hireflow.entity.type.RoleType;
import com.example.hireflow.repository.EmailVerificationTokenRepository;
import com.example.hireflow.repository.PasswordResetTokenRepository;
import com.example.hireflow.repository.UserRepository;
import com.example.hireflow.service.AuthEmailDispatchPort;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@Import(AuthAndSecurityIntegrationTest.TestDispatchConfig.class)
class AuthAndSecurityIntegrationTest {

    @TestConfiguration
    static class TestDispatchConfig {
        @Bean
        @Primary
        CapturingAuthEmailDispatchPort capturingAuthEmailDispatchPort() {
            return new CapturingAuthEmailDispatchPort();
        }
    }

    static class CapturingAuthEmailDispatchPort implements AuthEmailDispatchPort {
        final Map<String, String> verificationTokens = new ConcurrentHashMap<>();
        final Map<String, String> resetTokens = new ConcurrentHashMap<>();

        @Override
        public void sendEmailVerification(Long userId, String email, String rawToken) {
            verificationTokens.put(email, rawToken);
        }

        @Override
        public void sendPasswordReset(Long userId, String email, String rawToken) {
            resetTokens.put(email, rawToken);
        }
    }

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmailVerificationTokenRepository emailVerificationTokenRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter springSecurityFilterChain;

    @Autowired
    private TestDatabaseCleanup databaseCleanup;

    @Autowired
    private CapturingAuthEmailDispatchPort dispatchPort;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(webApplicationContext)
                .addFilters(springSecurityFilterChain)
                .build();

        databaseCleanup.resetAll();
        dispatchPort.verificationTokens.clear();
        dispatchPort.resetTokens.clear();
    }

    @Test
    void publicHealthIsPermittedAndProtectedEndpointReturns401Json() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(content().string("HireFlow backend is running"));

        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void publicRegistrationAllowsApplicantAndProviderNormalizesEmailAndBlocksAdmin() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "  Alice.Applicant@Example.COM ",
                                  "password": "Password123!",
                                  "firstName": "Alice",
                                  "lastName": "Dev",
                                  "phone": "+8801700000000",
                                  "role": "APPLICANT"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("alice.applicant@example.com"))
                .andExpect(jsonPath("$.role").value("APPLICANT"))
                .andExpect(jsonPath("$.emailVerified").value(false));

        // Duplicate email with different casing returns 409
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "alice.applicant@example.com",
                                  "password": "Password123!",
                                  "firstName": "Alice",
                                  "lastName": "Dup"
                                }
                                """))
                .andExpect(status().isConflict());

        // Job Provider registration allowed
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "hr@company.com",
                                  "password": "Password123!",
                                  "firstName": "HR",
                                  "lastName": "Lead",
                                  "role": "JOB_PROVIDER"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("JOB_PROVIDER"));

        // Public ADMIN registration must be rejected
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "evil-admin@example.com",
                                  "password": "Password123!",
                                  "firstName": "Evil",
                                  "lastName": "Admin",
                                  "role": "ADMIN"
                                }
                                """))
                .andExpect(status().isBadRequest());

        assertFalse(userRepository.existsByEmailIgnoreCase("evil-admin@example.com"));
    }

    @Test
    void rbacEnforcesAdminOnlyUsersEndpointsAndSelfProfileIsolation() throws Exception {
        User admin = createPersistedUser("admin@hireflow.test", "AdminPass123!", RoleType.ADMIN, AccountStatus.ACTIVE);
        User applicant = createPersistedUser("seeker@hireflow.test", "SeekerPass123!", RoleType.APPLICANT, AccountStatus.ACTIVE);
        User provider = createPersistedUser("employer@hireflow.test", "EmployerPass123!", RoleType.JOB_PROVIDER, AccountStatus.ACTIVE);

        String applicantToken = loginAndGetToken("seeker@hireflow.test", "SeekerPass123!");
        String providerToken = loginAndGetToken("employer@hireflow.test", "EmployerPass123!");
        String adminToken = loginAndGetToken("admin@hireflow.test", "AdminPass123!");

        // Non-admins blocked from /api/v1/users/**
        mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + applicantToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/users/" + admin.getId()).header("Authorization", "Bearer " + providerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + applicantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "escalated@hireflow.test",
                                  "password": "Password123!",
                                  "firstName": "Hack",
                                  "lastName": "Attempt",
                                  "role": "ADMIN"
                                }
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/users/" + applicant.getId())
                        .header("Authorization", "Bearer " + applicantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "role": "ADMIN"
                                }
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/users/" + provider.getId())
                        .header("Authorization", "Bearer " + applicantToken))
                .andExpect(status().isForbidden());

        // Provider cannot access applicant profile endpoints
        mockMvc.perform(get("/api/v1/applicants/me/profile")
                        .header("Authorization", "Bearer " + providerToken))
                .andExpect(status().isForbidden());

        // Applicant can read and self-update /api/v1/users/me without changing role
        mockMvc.perform(patch("/api/v1/users/me")
                        .header("Authorization", "Bearer " + applicantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "UpdatedSeeker",
                                  "phone": "+8801800000000"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("UpdatedSeeker"))
                .andExpect(jsonPath("$.role").value("APPLICANT"));

        // Admin can list and create users
        mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void emailVerificationPasswordResetChangePasswordLogoutAndSuspendedUserTokenRevocationWork() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "verify-me@example.com",
                                  "password": "OldPassword123!",
                                  "firstName": "Verify",
                                  "lastName": "Candidate",
                                  "role": "APPLICANT"
                                }
                                """))
                .andExpect(status().isCreated());

        String verifyToken = dispatchPort.verificationTokens.get("verify-me@example.com");
        assertNotNull(verifyToken);

        // Verify email succeeds once, fails on replay
        mockMvc.perform(post("/api/v1/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + verifyToken + "\"}"))
                .andExpect(status().isOk());

        assertTrue(userRepository.findByEmailIgnoreCase("verify-me@example.com").orElseThrow().isEmailVerified());

        mockMvc.perform(post("/api/v1/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + verifyToken + "\"}"))
                .andExpect(status().isBadRequest());

        String jwtBeforeLogout = loginAndGetToken("verify-me@example.com", "OldPassword123!");

        // Logout invalidates the current JWT immediately
        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + jwtBeforeLogout))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + jwtBeforeLogout))
                .andExpect(status().isUnauthorized());

        // Forgot & reset password flow (anti-enumeration generic 200 for unknown email too)
        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"unknown-user@example.com\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"verify-me@example.com\"}"))
                .andExpect(status().isOk());

        String resetToken = dispatchPort.resetTokens.get("verify-me@example.com");
        assertNotNull(resetToken);

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + resetToken + "\",\"newPassword\":\"ResetPass123!\"}"))
                .andExpect(status().isOk());

        // Reusing reset token fails
        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + resetToken + "\",\"newPassword\":\"AnotherPass123!\"}"))
                .andExpect(status().isBadRequest());

        String jwtAfterReset = loginAndGetToken("verify-me@example.com", "ResetPass123!");

        // Change password rejects wrong current password, succeeds with right one & revokes token
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + jwtAfterReset)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"WrongPass\",\"newPassword\":\"FinalPass123!\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + jwtAfterReset)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"ResetPass123!\",\"newPassword\":\"FinalPass123!\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + jwtAfterReset))
                .andExpect(status().isUnauthorized());

        String activeJwt = loginAndGetToken("verify-me@example.com", "FinalPass123!");

        // Suspending the user immediately blocks their existing JWT
        User user = userRepository.findByEmailIgnoreCase("verify-me@example.com").orElseThrow();
        user.setAccountStatus(AccountStatus.SUSPENDED);
        userRepository.save(user);

        mockMvc.perform(get("/api/v1/users/me")
                        .header("Authorization", "Bearer " + activeJwt))
                .andExpect(status().isUnauthorized());
    }

    private User createPersistedUser(String email, String rawPassword, RoleType role, AccountStatus status) {
        User user = User.builder()
                .email(email)
                .password(passwordEncoder.encode(rawPassword))
                .firstName("Test")
                .lastName(role.name())
                .role(role)
                .accountStatus(status)
                .emailVerified(true)
                .tokenVersion(0)
                .build();
        return userRepository.save(user);
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();

        return JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }
}
