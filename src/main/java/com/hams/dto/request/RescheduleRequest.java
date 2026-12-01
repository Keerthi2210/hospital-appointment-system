package com.hams.dto.request;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;

public record RescheduleRequest(

        @NotNull(message = "New date is required")
        LocalDate date,

        @NotNull(message = "New start time is required")
        LocalTime startTime
) {
}