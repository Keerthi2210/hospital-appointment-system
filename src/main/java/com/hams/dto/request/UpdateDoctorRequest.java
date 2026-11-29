package com.hams.dto.request;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateDoctorRequest(

        @NotBlank(message = "Full name is required")
        @Size(max = 100, message = "Full name must be at most 100 characters")
        String fullName,

        @NotNull(message = "Specialization is required")
        Long specializationId,

        @Size(max = 150, message = "Qualification must be at most 150 characters")
        String qualification,

        @NotNull(message = "Experience is required")
        @Min(value = 0, message = "Experience cannot be negative")
        @Max(value = 60, message = "Experience must be at most 60 years")
        Integer experienceYears,

        @NotNull(message = "Consultation fee is required")
        @DecimalMin(value = "0.0", message = "Consultation fee cannot be negative")
        @Digits(integer = 8, fraction = 2, message = "Consultation fee must have at most 2 decimal places")
        BigDecimal consultationFee
) {
}