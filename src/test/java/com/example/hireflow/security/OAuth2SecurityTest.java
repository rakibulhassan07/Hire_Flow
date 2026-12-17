package com.example.hireflow.security;

import com.example.hireflow.entity.User;
import com.example.hireflow.entity.type.AccountStatus;
import com.example.hireflow.entity.type.RoleType;
import com.example.hireflow.repository.UserRepository;
import com.example.hireflow.security.oauth2.OAuth2AuthenticationSuccessHandler;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OAuth2SecurityTest {

    private static final String TEST_SECRET = "test-only-jwt-signing-key-at-least-32-bytes-long-for-hs256";

    @Test
    void successHandlerPreservesTokenJsonContractForActiveUser() throws Exception {
        UserRepository userRepository = mock(UserRepository.class);
        JwtService jwtService = new JwtService(TEST_SECRET, 900_000L);
        OAuth2AuthenticationSuccessHandler handler = new OAuth2AuthenticationSuccessHandler(jwtService, userRepository);

        User activeUser = User.builder()
                .id(7L)
                .email("oauth@example.com")
                .firstName("OAuth")
                .lastName("User")
                .role(RoleType.APPLICANT)
                .accountStatus(AccountStatus.ACTIVE)
                .emailVerified(true)
                .tokenVersion(0)
                .build();
        when(userRepository.findByEmailIgnoreCase("oauth@example.com")).thenReturn(Optional.of(activeUser));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        OAuth2User oauth2User = new DefaultOAuth2User(
                List.of(),
                Map.of("email", "  OAuth@Example.COM  ", "sub", "google-123"),
                "email"
        );
        TestingAuthenticationToken auth = new TestingAuthenticationToken(oauth2User, null);
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(new MockHttpServletRequest(), response, auth);

        assertEquals(200, response.getStatus());
        assertEquals("application/json;charset=UTF-8", response.getContentType());
        assertTrue(response.getContentAsString().startsWith("{\"token\": \""));
        verify(userRepository).save(argThat(u -> u.getLastLoginAt() != null));
    }

    @Test
    void successHandlerBlocksSuspendedUserFromReceivingJwt() throws Exception {
        UserRepository userRepository = mock(UserRepository.class);
        JwtService jwtService = new JwtService(TEST_SECRET, 900_000L);
        OAuth2AuthenticationSuccessHandler handler = new OAuth2AuthenticationSuccessHandler(jwtService, userRepository);

        User suspendedUser = User.builder()
                .id(8L)
                .email("suspended@example.com")
                .firstName("Blocked")
                .lastName("User")
                .role(RoleType.APPLICANT)
                .accountStatus(AccountStatus.SUSPENDED)
                .emailVerified(true)
                .tokenVersion(0)
                .build();
        when(userRepository.findByEmailIgnoreCase("suspended@example.com")).thenReturn(Optional.of(suspendedUser));

        OAuth2User oauth2User = new DefaultOAuth2User(
                List.of(),
                Map.of("email", "suspended@example.com", "sub", "google-999"),
                "email"
        );
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(
                new MockHttpServletRequest(),
                response,
                new TestingAuthenticationToken(oauth2User, null)
        );

        assertEquals(403, response.getStatus());
        assertFalse(response.getContentAsString().contains("token"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void successHandlerRedirectsWithFragmentTokenWhenRedirectUriConfigured() throws Exception {
        UserRepository userRepository = mock(UserRepository.class);
        JwtService jwtService = new JwtService(TEST_SECRET, 900_000L);
        OAuth2AuthenticationSuccessHandler handler = new OAuth2AuthenticationSuccessHandler(
                jwtService,
                userRepository,
                "http://localhost:5173/oauth2/callback"
        );

        User activeUser = User.builder()
                .id(9L)
                .email("spa@example.com")
                .firstName("SPA")
                .lastName("User")
                .role(RoleType.APPLICANT)
                .accountStatus(AccountStatus.ACTIVE)
                .emailVerified(true)
                .tokenVersion(0)
                .build();
        when(userRepository.findByEmailIgnoreCase("spa@example.com")).thenReturn(Optional.of(activeUser));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        OAuth2User oauth2User = new DefaultOAuth2User(
                List.of(),
                Map.of("email", "spa@example.com", "sub", "google-spa"),
                "email"
        );
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationSuccess(
                new MockHttpServletRequest(),
                response,
                new TestingAuthenticationToken(oauth2User, null)
        );

        assertEquals(302, response.getStatus());
        assertNotNull(response.getRedirectedUrl());
        assertTrue(response.getRedirectedUrl().startsWith("http://localhost:5173/oauth2/callback#token="));
    }
}
