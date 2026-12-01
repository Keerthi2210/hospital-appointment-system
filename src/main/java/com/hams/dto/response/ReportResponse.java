package com.hams.dto.response;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.hams.entity.AppointmentStatus;

public record ReportResponse(
        String period,
        LocalDate fromDate,
        LocalDate toDate,
        long totalAppointments,
        Map<AppointmentStatus, Long> byStatus,
        List<DoctorReportRow> byDoctor
) {
}