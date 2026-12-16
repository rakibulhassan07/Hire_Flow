package com.example.hireflow.service.impl;

import com.example.hireflow.service.AuthEmailDispatchPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Phase 1 safe log-only dispatcher: never logs raw tokens, passwords, or PII beyond internal userId.
 */
@Slf4j
@Component
public class LoggingAuthEmailDispatchAdapter implements AuthEmailDispatchPort {

    @Override
    public void sendEmailVerification(Long userId, String email, String rawToken) {
        log.info("Queued email verification token dispatch for userId={}", userId);
    }

    @Override
    public void sendPasswordReset(Long userId, String email, String rawToken) {
        log.info("Queued password reset token dispatch for userId={}", userId);
    }
}
