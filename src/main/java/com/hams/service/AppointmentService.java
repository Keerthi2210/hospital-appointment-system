package com.hams.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hams.dto.request.BookAppointmentRequest;
import com.hams.dto.response.AppointmentResponse;
import com.hams.dto.response.SlotResponse;
import com.hams.entity.AccountStatus;
import com.hams.entity.Appointment;
import com.hams.entity.AppointmentStatus;
import com.hams.entity.Doctor;
import com.hams.entity.DoctorAvailability;
import com.hams.entity.Patient;
import com.hams.exception.BusinessRuleException;
import com.hams.exception.DuplicateResourceException;
import com.hams.exception.ResourceNotFoundException;
import com.hams.repository.AppointmentRepository;
import com.hams.repository.BlockedDateRepository;
import com.hams.repository.DoctorAvailabilityRepository;
import com.hams.repository.DoctorRepository;
import com.hams.repository.PatientRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private static final DateTimeFormatter CODE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final BlockedDateRepository blockedDateRepository;
    private final Clock clock;

    @Transactional
    public AppointmentResponse book(Long userId, BookAppointmentRequest request) {
        // 1. Lock the doctor first, then the patient (always the same order, so two bookings can't deadlock)
        Doctor doctor = doctorRepository.findByIdForUpdate(request.doctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor with id " + request.doctorId() + " not found"));
        if (doctor.getUser().getAccountStatus() != AccountStatus.ACTIVE) {
            throw new BusinessRuleException("This doctor is not accepting appointments");
        }
        Patient patient = patientRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));

        // 2. No bookings in the past
        LocalDate date = request.date();
        LocalDate today = LocalDate.now(clock);
        LocalTime now = LocalTime.now(clock);
        if (date.isBefore(today) || (date.equals(today) && !request.startTime().isAfter(now))) {
            throw new BusinessRuleException("Cannot book an appointment in the past");
        }

        // 3. The doctor must be working that day
        if (blockedDateRepository.existsByDoctorIdAndBlockedDate(doctor.getId(), date)) {
            throw new BusinessRuleException("Doctor is on leave on " + date);
        }
        DoctorAvailability schedule = availabilityRepository.findByDoctorIdAndDayOfWeek(doctor.getId(), date.getDayOfWeek())
                .orElseThrow(() -> new BusinessRuleException("Doctor does not work on " + date.getDayOfWeek()));

        // 4. The time must be one of the doctor's slots, and still free
        List<SlotCalculator.BookedTime> booked = appointmentRepository
                .findByDoctorIdAndAppointmentDateAndStatus(doctor.getId(), date, AppointmentStatus.CONFIRMED)
                .stream()
                .map(a -> new SlotCalculator.BookedTime(a.getStartTime(), a.getEndTime()))
                .toList();
        SlotResponse slot = SlotCalculator.calculate(schedule.getStartTime(), schedule.getEndTime(),
                        schedule.getSlotDurationMinutes(), booked, date.equals(today), now)
                .stream()
                .filter(s -> s.startTime().equals(request.startTime()))
                .findFirst()
                .orElseThrow(() -> new BusinessRuleException("Selected time is not a valid slot in the doctor's schedule"));
        if (!slot.available()) {
            throw new DuplicateResourceException("This slot is already booked. Please pick another.");
        }

        // 5. The patient can't be in two places at once
        if (appointmentRepository.existsPatientOverlap(patient.getId(), date, slot.startTime(), slot.endTime(),
                AppointmentStatus.CONFIRMED)) {
            throw new DuplicateResourceException("You already have an appointment at this time");
        }

        // 6. Save. The database unique index is the final safety net.
        Appointment appointment = new Appointment();
        appointment.setAppointmentCode(generateCode(date));
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setAppointmentDate(date);
        appointment.setStartTime(slot.startTime());
        appointment.setEndTime(slot.endTime());
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        appointment.setReason(request.reason());
        appointment.setRescheduleCount(0);
        try {
            appointmentRepository.saveAndFlush(appointment);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateResourceException("This slot was just booked. Please pick another.");
        }

        return AppointmentResponse.from(appointment);
    }

    private String generateCode(LocalDate date) {
        String random = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return "APT-" + date.format(CODE_DATE) + "-" + random;
    }
}