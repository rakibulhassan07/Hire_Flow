package com.example.hireflow.service;

/**
 * Outbound auth-token delivery boundary (stubbed safely in Phase 1; wired to async email in Phase 6).
 */
public interface AuthEmailDispatchPort {

    void sendEmailVerification(Long userId, String email, String rawToken);

    void sendPasswordReset(Long userId, String email, String rawToken);
}
