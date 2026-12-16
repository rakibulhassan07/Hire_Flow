package com.example.hireflow.security;

import com.example.hireflow.entity.User;
import com.example.hireflow.entity.type.AccountStatus;
import com.example.hireflow.entity.type.RoleType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CustomUserDetailsTest {

    private CustomUserDetails buildDetails(RoleType role, AccountStatus status) {
        User user = User.builder()
                .id(1L)
                .email("user@example.com")
                .password("hashed")
                .firstName("First")
                .lastName("Last")
                .role(role)
                .accountStatus(status)
                .emailVerified(true)
                .build();
        return new CustomUserDetails(user);
    }

    @Test
    void mapsRoleToSpringSecurityAuthority() {
        CustomUserDetails provider = buildDetails(RoleType.JOB_PROVIDER, AccountStatus.ACTIVE);

        assertTrue(provider.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_JOB_PROVIDER")));
        assertTrue(provider.isEnabled());
        assertTrue(provider.isAccountNonLocked());
    }

    @Test
    void suspendedUserIsLockedAndDisabled() {
        CustomUserDetails suspended = buildDetails(RoleType.APPLICANT, AccountStatus.SUSPENDED);

        assertFalse(suspended.isAccountNonLocked());
        assertFalse(suspended.isEnabled());
    }

    @Test
    void inactiveAndDeletedUsersAreDisabled() {
        assertFalse(buildDetails(RoleType.APPLICANT, AccountStatus.INACTIVE).isEnabled());
        assertFalse(buildDetails(RoleType.APPLICANT, AccountStatus.DELETED).isEnabled());
    }
}
