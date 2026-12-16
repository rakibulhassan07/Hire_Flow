package com.example.hireflow.dto.company;

import com.example.hireflow.entity.type.VerificationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CompanyVerificationDecisionRequest(

        @NotNull(message = "Verification status decision is required")
        VerificationStatus status,

        @Size(max = 1000, message = "Review notes cannot exceed 1000 characters")
        String notes
) {
}
