package com.example.hireflow.dto.admin;

import jakarta.validation.constraints.NotNull;

public record CategoryStatusUpdateRequest(
        @NotNull(message = "Active flag is required")
        Boolean active
) {
}
