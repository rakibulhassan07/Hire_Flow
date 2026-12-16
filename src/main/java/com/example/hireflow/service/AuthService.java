package com.example.hireflow.service;

import com.example.hireflow.dto.auth.*;
import com.example.hireflow.entity.EmailVerificationToken;
import com.example.hireflow.entity.PasswordResetToken;
import com.example.hireflow.entity.User;
import com.example.hireflow.entity.type.AccountStatus;
import com.example.hireflow.entity.type.RoleType;
import com.example.hireflow.exception.BadRequestException;
import com.example.hireflow.exception.DuplicateResourceException;
import com.example.hireflow.exception.ResourceNotFoundException;
import com.example.hireflow.repository.EmailVerificationTokenRepository;
import com.example.hireflow.repository.PasswordResetTokenRepository;
import com.example.hireflow.repository.UserRepository;
import com.example.hireflow.security.CustomUserDetails;
import com.example.hireflow.security.EmailNormalizer;
import com.example.hireflow.security.JwtService;
import com.example.hireflow.security.TokenHashUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthEmailDispatchPort authEmailDispatchPort;

    @Value("${app.auth.email-verification-ttl-minutes:1440}")
    private long emailVerificationTtlMinutes;

    @Value("${app.auth.password-reset-ttl-minutes:30}")
    private long passwordResetTtlMinutes;

    public RegisterResponse register(RegisterRequest request) {
        RoleType requestedRole = request.role() != null ? request.role() : RoleType.APPLICANT;
        if (requestedRole != RoleType.APPLICANT && requestedRole != RoleType.JOB_PROVIDER) {
            throw new BadRequestException("Public registration is only allowed for APPLICANT or JOB_PROVIDER");
        }

        String normalizedEmail = EmailNormalizer.normalize(request.email());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("User already exists with email: " + normalizedEmail);
        }

        User user = User.builder()
                .email(normalizedEmail)
                .password(passwordEncoder.encode(request.password()))
                .firstName(request.firstName().trim())
                .lastName(request.lastName().trim())
                .phone(request.phone() != null ? request.phone().trim() : null)
                .role(requestedRole)
                .accountStatus(AccountStatus.ACTIVE)
                .emailVerified(false)
                .tokenVersion(0)
                .build();

        User savedUser = userRepository.save(user);

        String rawToken = TokenHashUtil.generateRawToken();
        EmailVerificationToken verificationToken = EmailVerificationToken.builder()
                .user(savedUser)
                .tokenHash(TokenHashUtil.sha256(rawToken))
                .expiresAt(Instant.now().plus(emailVerificationTtlMinutes, ChronoUnit.MINUTES))
                .build();
        emailVerificationTokenRepository.save(verificationToken);

        authEmailDispatchPort.sendEmailVerification(savedUser.getId(), savedUser.getEmail(), rawToken);

        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getEmail(),
                savedUser.getFirstName(),
                savedUser.getLastName(),
                savedUser.getRole(),
                savedUser.getAccountStatus(),
                savedUser.isEmailVerified(),
                "Registration successful. Please verify your email address."
        );
    }

    public LoginResponse login(LoginRequest request) {
        String normalizedEmail = EmailNormalizer.normalize(request.email());

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        User user = userDetails.getUser();
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        String token = jwtService.generateToken(userDetails);

        return new LoginResponse(
                token,
                "Bearer",
                user.getId(),
                user.getEmail(),
                user.getRole()
        );
    }

    public MessageResponse verifyEmail(VerifyEmailRequest request) {
        String tokenHash = TokenHashUtil.sha256(request.token().trim());
        EmailVerificationToken verificationToken = emailVerificationTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BadRequestException("Invalid or expired verification token"));

        Instant now = Instant.now();
        if (verificationToken.getUsedAt() != null || !verificationToken.getExpiresAt().isAfter(now)) {
            throw new BadRequestException("Invalid or expired verification token");
        }

        User user = verificationToken.getUser();
        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Account is not active");
        }

        verificationToken.setUsedAt(now);
        user.setEmailVerified(true);
        emailVerificationTokenRepository.save(verificationToken);
        userRepository.save(user);

        return MessageResponse.of("Email verified successfully");
    }

    public MessageResponse forgotPassword(ForgotPasswordRequest request) {
        String normalizedEmail = EmailNormalizer.normalize(request.email());

        userRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(user -> user.getAccountStatus() == AccountStatus.ACTIVE)
                .ifPresent(user -> {
                    String rawToken = TokenHashUtil.generateRawToken();
                    PasswordResetToken resetToken = PasswordResetToken.builder()
                            .user(user)
                            .tokenHash(TokenHashUtil.sha256(rawToken))
                            .expiresAt(Instant.now().plus(passwordResetTtlMinutes, ChronoUnit.MINUTES))
                            .build();
                    passwordResetTokenRepository.save(resetToken);
                    authEmailDispatchPort.sendPasswordReset(user.getId(), user.getEmail(), rawToken);
                });

        return MessageResponse.of("If an account exists for that email, password reset instructions have been sent");
    }

    public MessageResponse resetPassword(ResetPasswordRequest request) {
        String tokenHash = TokenHashUtil.sha256(request.token().trim());
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BadRequestException("Invalid or expired reset token"));

        Instant now = Instant.now();
        if (resetToken.getUsedAt() != null || !resetToken.getExpiresAt().isAfter(now)) {
            throw new BadRequestException("Invalid or expired reset token");
        }

        User user = resetToken.getUser();
        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Account is not active");
        }

        resetToken.setUsedAt(now);
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        incrementTokenVersion(user);

        passwordResetTokenRepository.save(resetToken);
        userRepository.save(user);

        return MessageResponse.of("Password reset successfully");
    }

    public MessageResponse changePassword(Long userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (user.getPassword() == null || !passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw new BadRequestException("New password must differ from current password");
        }

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        incrementTokenVersion(user);
        userRepository.save(user);

        return MessageResponse.of("Password changed successfully");
    }

    public MessageResponse logout(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        incrementTokenVersion(user);
        userRepository.save(user);
        return MessageResponse.of("Logged out successfully");
    }

    private void incrementTokenVersion(User user) {
        int current = user.getTokenVersion() != null ? user.getTokenVersion() : 0;
        user.setTokenVersion(current + 1);
    }
}
