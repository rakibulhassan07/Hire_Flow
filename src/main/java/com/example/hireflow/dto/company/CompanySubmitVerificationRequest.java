package com.example.hireflow.dto.company;

import jakarta.validation.constraints.Size;

public record CompanySubmitVerificationRequest(
        @Size(max = 1000, message = "Verification notes cannot exceed 1000 characters")
        String notes
) {
}
