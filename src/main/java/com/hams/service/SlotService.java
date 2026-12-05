package com.hams.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hams.dto.response.NextAvailableResponse;
import com.hams.dto.response.SlotResponse;
import com.hams.dto.response.SlotsResponse;
import com.hams.entity.AccountStatus;
import com.hams.entity.AppointmentStatus;
import com.hams.entity.BlockedDate;
import com.hams.entity.Doctor;
import com.hams.entity.DoctorAvailability;
import com.hams.exception.BusinessRuleException;
import com.hams.exception.ResourceNotFoundException;
import com.hams.repository.AppointmentRepository;
import com.hams.repository.BlockedDateRepository;
import com.hams.repository.DoctorAvailabilityRepository;
import com.hams.repository.DoctorRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SlotService {

    private static final int LOOKAHEAD_DAYS = 30;

    private final DoctorRepository doctorRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final BlockedDateRepository blockedDateRepository;
    private final AppointmentRepository appointmentRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public SlotsResponse getSlots(Long doctorId, LocalDate date) {
        Doctor doctor = findActiveDoctor(doctorId);
        LocalDate today = LocalDate.now(clock);
        if (date.isBefore(today)) {
            throw new BusinessRuleException("Cannot show slots for a past date");
        }
        if (blockedDateRepository.existsByDoctorIdAndBlockedDate(doctorId, date)) {
            return empty(doctor, date, "Doctor is on leave on this date");
        }
        Optional<DoctorAvailability> availability =
                availabilityRepository.findByDoctorIdAndDayOfWeek(doctorId, date.getDayOfWeek());
        if (availability.isEmpty()) {
            return empty(doctor, date, "Doctor does not work on " + date.getDayOfWeek());
        }
        DoctorAvailability schedule = availability.get();
        List<SlotResponse> slots = SlotCalculator.calculate(
                schedule.getStartTime(), schedule.getEndTime(), schedule.getSlotDurationMinutes(),
                bookedTimes(doctorId, date), date.equals(today), LocalTime.now(clock));
        return new SlotsResponse(doctor.getId(), doctor.getFullName(), date,
                schedule.getSlotDurationMinutes(), null, slots);
    }

    @Transactional(readOnly = true)
    public NextAvailableResponse nextAvailable(Long doctorId) {
        findActiveDoctor(doctorId);
        LocalDate today = LocalDate.now(clock);
        LocalTime now = LocalTime.now(clock);

        Map<DayOfWeek, DoctorAvailability> schedule = availabilityRepository.findByDoctorId(doctorId).stream()
                .collect(Collectors.toMap(DoctorAvailability::getDayOfWeek, a -> a));
        if (schedule.isEmpty()) {
            return new NextAvailableResponse(null, 0, false);
        }
        Set<LocalDate> leaveDays = blockedDateRepository
                .findByDoctorIdAndBlockedDateGreaterThanEqualOrderByBlockedDateAsc(doctorId, today).stream()
                .map(BlockedDate::getBlockedDate)
                .collect(Collectors.toSet());

        for (int i = 0; i <= LOOKAHEAD_DAYS; i++) {
            LocalDate date = today.plusDays(i);
            DoctorAvailability day = schedule.get(date.getDayOfWeek());
            if (day == null || leaveDays.contains(date)) {
                continue;
            }
            long free = SlotCalculator.calculate(day.getStartTime(), day.getEndTime(), day.getSlotDurationMinutes(),
                            bookedTimes(doctorId, date), date.equals(today), now)
                    .stream()
                    .filter(SlotResponse::available)
                    .count();
            if (free > 0) {
                return new NextAvailableResponse(date, (int) free, date.equals(today));
            }
        }
        return new NextAvailableResponse(null, 0, false);
    }

    private Doctor findActiveDoctor(Long doctorId) {
        return doctorRepository.findById(doctorId)
                .filter(d -> d.getUser().getAccountStatus() == AccountStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor with id " + doctorId + " not found"));
    }

    private List<SlotCalculator.BookedTime> bookedTimes(Long doctorId, LocalDate date) {
        return appointmentRepository
                .findByDoctorIdAndAppointmentDateAndStatus(doctorId, date, AppointmentStatus.CONFIRMED)
                .stream()
                .map(a -> new SlotCalculator.BookedTime(a.getStartTime(), a.getEndTime()))
                .toList();
    }

    private SlotsResponse empty(Doctor doctor, LocalDate date, String message) {
        return new SlotsResponse(doctor.getId(), doctor.getFullName(), date, null, message, List.of());
    }
}