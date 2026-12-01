package com.hams.dto.response;

public record DoctorReportRow(
        Long doctorId,
        String doctorName,
        Long totalAppointments,
        Long completed,
        Long cancelled
) {
}