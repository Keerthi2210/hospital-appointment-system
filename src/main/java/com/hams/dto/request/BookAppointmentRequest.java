package com.hams.dto.request;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BookAppointmentRequest(

        @NotNull(message = "Doctor is required")
        Long doctorId,

        @NotNull(message = "Date is required")
        LocalDate date,

        @NotNull(message = "Start time is required")
        LocalTime startTime,

        @Size(max = 255, message = "Reason must be at most 255 characters")
        String reason
) {
}