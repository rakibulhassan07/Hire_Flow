package com.example.hireflow.dto.admin;

import com.example.hireflow.entity.type.AccountStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AdminUserStatusUpdateRequest(

        @NotNull(message = "Account status is required")
        AccountStatus accountStatus,

        @Size(max = 500, message = "Reason cannot exceed 500 characters")
        String reason
) {
}
