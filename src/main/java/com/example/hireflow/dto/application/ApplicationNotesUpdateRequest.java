package com.example.hireflow.dto.application;

import jakarta.validation.constraints.Size;

public record ApplicationNotesUpdateRequest(
        @Size(max = 10000, message = "Internal notes cannot exceed 10000 characters")
        String internalNotes
) {
}
