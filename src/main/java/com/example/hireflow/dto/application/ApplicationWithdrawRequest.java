package com.example.hireflow.dto.application;

import jakarta.validation.constraints.Size;

public record ApplicationWithdrawRequest(
        @Size(max = 1000, message = "Withdrawal reason cannot exceed 1000 characters")
        String reason
) {
}
