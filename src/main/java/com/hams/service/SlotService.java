package com.hams.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hams.dto.response.SlotResponse;
import com.hams.dto.response.SlotsResponse;
import com.hams.entity.AccountStatus;
import com.hams.entity.Appointment;
import com.hams.entity.AppointmentStatus;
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

    private final DoctorRepository doctorRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final BlockedDateRepository blockedDateRepository;
    private final AppointmentRepository appointmentRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public SlotsResponse getSlots(Long doctorId, LocalDate date) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .filter(d -> d.getUser().getAccountStatus() == AccountStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor with id " + doctorId + " not found"));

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

        List<SlotCalculator.BookedTime> booked = appointmentRepository
                .findByDoctorIdAndAppointmentDateAndStatus(doctorId, date, AppointmentStatus.CONFIRMED)
                .stream()
                .map((Appointment a) -> new SlotCalculator.BookedTime(a.getStartTime(), a.getEndTime()))
                .toList();

        List<SlotResponse> slots = SlotCalculator.calculate(
                schedule.getStartTime(), schedule.getEndTime(), schedule.getSlotDurationMinutes(),
                booked, date.equals(today), LocalTime.now(clock));

        return new SlotsResponse(doctor.getId(), doctor.getFullName(), date,
                schedule.getSlotDurationMinutes(), null, slots);
    }

    private SlotsResponse empty(Doctor doctor, LocalDate date, String message) {
        return new SlotsResponse(doctor.getId(), doctor.getFullName(), date, null, message, List.of());
    }
}