package com.example.hireflow.security.oauth2;

import com.example.hireflow.entity.User;
import com.example.hireflow.entity.type.AccountStatus;
import com.example.hireflow.exception.ResourceNotFoundException;
import com.example.hireflow.repository.UserRepository;
import com.example.hireflow.security.CustomUserDetails;
import com.example.hireflow.security.EmailNormalizer;
import com.example.hireflow.security.JwtService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Component
public class OAuth2AuthenticationSuccessHandler
        implements AuthenticationSuccessHandler {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final String redirectUri;

    public OAuth2AuthenticationSuccessHandler(JwtService jwtService, UserRepository userRepository) {
        this(jwtService, userRepository, "");
    }

    @Autowired
    public OAuth2AuthenticationSuccessHandler(
            JwtService jwtService,
            UserRepository userRepository,
            @Value("${app.oauth2.redirect-uri:}") String redirectUri
    ) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.redirectUri = redirectUri != null ? redirectUri.trim() : "";
    }

    @Override
    @Transactional
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException, ServletException {

        OAuth2User oauth2User =
                (OAuth2User) authentication.getPrincipal();

        String rawEmail = oauth2User.getAttribute("email");

        if (rawEmail == null || rawEmail.isBlank()) {
            throw new IllegalStateException(
                    "Email not found from OAuth2 provider"
            );
        }

        String email = EmailNormalizer.normalize(rawEmail);
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found with email: " + email
                        )
                );

        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"status\": 403, \"message\": \"Account is not active\"}");
            return;
        }

        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        CustomUserDetails userDetails = new CustomUserDetails(user);
        String token = jwtService.generateToken(userDetails);

        if (!redirectUri.isBlank()) {
            String targetUrl = redirectUri + "#token=" + URLEncoder.encode(token, StandardCharsets.UTF_8);
            response.sendRedirect(targetUrl);
            return;
        }

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(
                "{\"token\": \"" + token + "\"}"
        );
    }
}