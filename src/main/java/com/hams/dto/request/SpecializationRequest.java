package com.hams.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SpecializationRequest(

        @NotBlank(message = "Specialization name is required")
        @Size(max = 60, message = "Specialization name must be at most 60 characters")
        String name
) {
}