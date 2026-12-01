package com.hams.dto.request;

import com.hams.entity.AppointmentStatus;

import jakarta.validation.constraints.NotNull;

public record UpdateAppointmentStatusRequest(

        @NotNull(message = "Status is required")
        AppointmentStatus status
) {
}