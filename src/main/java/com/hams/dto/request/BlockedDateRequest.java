package com.hams.dto.request;

import java.time.LocalDate;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BlockedDateRequest(

        @NotNull(message = "Date is required")
        @FutureOrPresent(message = "Leave date cannot be in the past")
        LocalDate blockedDate,

        @Size(max = 200, message = "Reason must be at most 200 characters")
        String reason
) {
}