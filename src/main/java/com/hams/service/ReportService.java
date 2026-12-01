package com.hams.service;

import com.hams.dto.response.DoctorReportRow;
import com.hams.dto.response.ReportResponse;
import com.hams.dto.response.StatusCount;
import com.hams.entity.AppointmentStatus;
import com.hams.exception.BusinessRuleException;
import com.hams.repository.AppointmentRepository;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final AppointmentRepository appointmentRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public ReportResponse getReport(String period, LocalDate date) {
        String p = period.toLowerCase();
        LocalDate reference = date != null ? date : LocalDate.now(clock);

        LocalDate fromDate = switch (p) {
            case "daily" -> reference;
            case "weekly" -> reference.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case "monthly" -> reference.withDayOfMonth(1);
            default -> throw new BusinessRuleException("period must be 'daily', 'weekly' or 'monthly'");
        };
        LocalDate toDate = switch (p) {
            case "daily" -> reference;
            case "weekly" -> fromDate.plusDays(6);
            default -> reference.with(TemporalAdjusters.lastDayOfMonth());
        };

        Map<AppointmentStatus, Long> byStatus = new EnumMap<>(AppointmentStatus.class);
        for (AppointmentStatus status : AppointmentStatus.values()) {
            byStatus.put(status, 0L);
        }
        for (StatusCount row : appointmentRepository.countByStatusBetween(fromDate, toDate)) {
            byStatus.put(row.status(), row.count());
        }
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();

        List<DoctorReportRow> byDoctor = appointmentRepository.countByDoctorBetween(
                fromDate, toDate, AppointmentStatus.COMPLETED, AppointmentStatus.CANCELLED);

        return new ReportResponse(p, fromDate, toDate, total, byStatus, byDoctor);
    }
}