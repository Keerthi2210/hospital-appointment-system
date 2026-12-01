package com.hams.dto.response;

import com.hams.entity.AppointmentStatus;

public record StatusCount(AppointmentStatus status, Long count) {
}