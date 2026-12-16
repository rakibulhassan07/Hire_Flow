package com.example.hireflow.dto.auth;

import com.example.hireflow.entity.type.AccountStatus;
import com.example.hireflow.entity.type.RoleType;

public record RegisterResponse(
        Long userId,
        String email,
        String firstName,
        String lastName,
        RoleType role,
        AccountStatus accountStatus,
        boolean emailVerified,
        String message
) {
}
