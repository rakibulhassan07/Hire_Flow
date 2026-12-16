package com.example.hireflow.dto.company;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CompanyUpdateRequest(

        @NotBlank(message = "Company name is required")
        @Size(max = 200, message = "Company name cannot exceed 200 characters")
        String name,

        @Size(max = 10000)
        String description,

        @Size(max = 100)
        String industry,

        @Size(max = 50)
        String companySize,

        @Size(max = 500)
        String website,

        @Size(max = 200)
        String headquarters,

        @Email(message = "Contact email must be valid")
        @Size(max = 150)
        String contactEmail,

        @Size(max = 30)
        String contactPhone
) {
}
