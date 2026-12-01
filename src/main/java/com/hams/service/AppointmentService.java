package com.hams.service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hams.dto.request.BookAppointmentRequest;
import com.hams.dto.request.RescheduleRequest;
import com.hams.dto.response.AppointmentResponse;
import com.hams.dto.response.SlotResponse;
import com.hams.entity.AccountStatus;
import com.hams.entity.Appointment;
import com.hams.entity.AppointmentStatus;
import com.hams.entity.Doctor;
import com.hams.entity.DoctorAvailability;
import com.hams.entity.NotificationType;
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
    private static final int CHANGE_CUTOFF_HOURS = 2;
    private static final int MAX_RESCHEDULES = 2;

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final BlockedDateRepository blockedDateRepository;
    private final NotificationService notificationService;
    private final Clock clock;

    // ===================== Patient: book =====================

    @Transactional
    public AppointmentResponse book(Long userId, BookAppointmentRequest request) {
        Doctor doctor = lockActiveDoctor(request.doctorId());
        Patient patient = lockPatient(userId);
        SlotResponse slot = pickSlot(doctor, patient, request.date(), request.startTime(), null);

        Appointment appointment = new Appointment();
        appointment.setAppointmentCode(generateCode(request.date()));
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setAppointmentDate(request.date());
        appointment.setStartTime(slot.startTime());
        appointment.setEndTime(slot.endTime());
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        appointment.setReason(request.reason());
        appointment.setRescheduleCount(0);
        saveOrConflict(appointment);

        notifyBoth(appointment, NotificationType.BOOKING_CONFIRMED, "is confirmed");
        return AppointmentResponse.from(appointment);
    }

    // ===================== Patient: view =====================

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getMyAppointments(Long userId, String type) {
        Patient patient = patientRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
        LocalDate today = LocalDate.now(clock);
        LocalTime now = LocalTime.now(clock);

        List<Appointment> appointments = switch (type.toLowerCase()) {
            case "upcoming" -> appointmentRepository.findUpcomingForPatient(patient.getId(), AppointmentStatus.CONFIRMED, today, now);
            case "past" -> appointmentRepository.findPastForPatient(patient.getId(), AppointmentStatus.CONFIRMED, today, now);
            default -> throw new BusinessRuleException("type must be 'upcoming' or 'past'");
        };
        return appointments.stream().map(AppointmentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public AppointmentResponse getMyAppointment(Long userId, Long appointmentId) {
        return AppointmentResponse.from(findOwnedByPatient(userId, appointmentId));
    }

    // ===================== Patient: cancel =====================

    @Transactional
    public AppointmentResponse cancel(Long userId, Long appointmentId) {
        Appointment appointment = findOwnedByPatient(userId, appointmentId);
        ensureChangeable(appointment);

        appointment.setStatus(AppointmentStatus.CANCELLED);
        notifyBoth(appointment, NotificationType.APPOINTMENT_CANCELLED, "has been cancelled");
        return AppointmentResponse.from(appointment);
    }

    // ===================== Patient: reschedule =====================

    @Transactional
    public AppointmentResponse reschedule(Long userId, Long appointmentId, RescheduleRequest request) {
        Appointment appointment = findOwnedByPatient(userId, appointmentId);
        ensureChangeable(appointment);
        if (appointment.getRescheduleCount() >= MAX_RESCHEDULES) {
            throw new BusinessRuleException("An appointment can be rescheduled at most " + MAX_RESCHEDULES + " times");
        }

        Doctor doctor = lockActiveDoctor(appointment.getDoctor().getId());
        Patient patient = lockPatient(userId);
        SlotResponse slot = pickSlot(doctor, patient, request.date(), request.startTime(), appointment);

        appointment.setAppointmentDate(request.date());
        appointment.setStartTime(slot.startTime());
        appointment.setEndTime(slot.endTime());
        appointment.setRescheduleCount(appointment.getRescheduleCount() + 1);
        saveOrConflict(appointment);

        notifyBoth(appointment, NotificationType.APPOINTMENT_RESCHEDULED, "has been rescheduled");
        return AppointmentResponse.from(appointment);
    }

    // ===================== Doctor (used in Part B) =====================

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getDoctorAppointments(Long userId, LocalDate date, AppointmentStatus status) {
        Doctor doctor = findDoctorByUser(userId);
        return appointmentRepository.findForDoctor(doctor.getId(), date, status).stream()
                .map(AppointmentResponse::from)
                .toList();
    }

    @Transactional
    public AppointmentResponse updateStatusByDoctor(Long userId, Long appointmentId, AppointmentStatus newStatus) {
        Doctor doctor = findDoctorByUser(userId);
        Appointment appointment = appointmentRepository.findByIdAndDoctorId(appointmentId, doctor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment with id " + appointmentId + " not found"));
        if (newStatus != AppointmentStatus.COMPLETED && newStatus != AppointmentStatus.NO_SHOW) {
            throw new BusinessRuleException("A doctor can only mark an appointment as COMPLETED or NO_SHOW");
        }
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new BusinessRuleException("Only confirmed appointments can be updated");
        }
        LocalDateTime start = LocalDateTime.of(appointment.getAppointmentDate(), appointment.getStartTime());
        if (start.isAfter(LocalDateTime.now(clock))) {
            throw new BusinessRuleException("An appointment can only be marked after it has started");
        }
        appointment.setStatus(newStatus);
        return AppointmentResponse.from(appointment);
    }

    // ===================== Shared helpers =====================

    private SlotResponse pickSlot(Doctor doctor, Patient patient, LocalDate date, LocalTime startTime,
                                  Appointment excluding) {
        LocalDate today = LocalDate.now(clock);
        LocalTime now = LocalTime.now(clock);
        if (date.isBefore(today) || (date.equals(today) && !startTime.isAfter(now))) {
            throw new BusinessRuleException("Cannot book an appointment in the past");
        }
        if (blockedDateRepository.existsByDoctorIdAndBlockedDate(doctor.getId(), date)) {
            throw new BusinessRuleException("Doctor is on leave on " + date);
        }
        DoctorAvailability schedule = availabilityRepository.findByDoctorIdAndDayOfWeek(doctor.getId(), date.getDayOfWeek())
                .orElseThrow(() -> new BusinessRuleException("Doctor does not work on " + date.getDayOfWeek()));

        Long excludeId = excluding == null ? -1L : excluding.getId();
        List<SlotCalculator.BookedTime> booked = appointmentRepository
                .findByDoctorIdAndAppointmentDateAndStatus(doctor.getId(), date, AppointmentStatus.CONFIRMED)
                .stream()
                .filter(a -> !a.getId().equals(excludeId))
                .map(a -> new SlotCalculator.BookedTime(a.getStartTime(), a.getEndTime()))
                .toList();

        SlotResponse slot = SlotCalculator.calculate(schedule.getStartTime(), schedule.getEndTime(),
                        schedule.getSlotDurationMinutes(), booked, date.equals(today), now)
                .stream()
                .filter(s -> s.startTime().equals(startTime))
                .findFirst()
                .orElseThrow(() -> new BusinessRuleException("Selected time is not a valid slot in the doctor's schedule"));
        if (!slot.available()) {
            throw new DuplicateResourceException("This slot is already booked. Please pick another.");
        }
        if (appointmentRepository.existsPatientOverlap(patient.getId(), excludeId, date, slot.startTime(),
                slot.endTime(), AppointmentStatus.CONFIRMED)) {
            throw new DuplicateResourceException("You already have an appointment at this time");
        }
        return slot;
    }

    private void ensureChangeable(Appointment appointment) {
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new BusinessRuleException("Only confirmed appointments can be cancelled or rescheduled");
        }
        LocalDateTime start = LocalDateTime.of(appointment.getAppointmentDate(), appointment.getStartTime());
        if (Duration.between(LocalDateTime.now(clock), start).toMinutes() < CHANGE_CUTOFF_HOURS * 60L) {
            throw new BusinessRuleException(
                    "Appointments can only be changed at least " + CHANGE_CUTOFF_HOURS + " hours before they start");
        }
    }

    private Doctor lockActiveDoctor(Long doctorId) {
        Doctor doctor = doctorRepository.findByIdForUpdate(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor with id " + doctorId + " not found"));
        if (doctor.getUser().getAccountStatus() != AccountStatus.ACTIVE) {
            throw new BusinessRuleException("This doctor is not accepting appointments");
        }
        return doctor;
    }

    private Patient lockPatient(Long userId) {
        return patientRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
    }

    private Appointment findOwnedByPatient(Long userId, Long appointmentId) {
        return appointmentRepository.findByIdAndPatientUserId(appointmentId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment with id " + appointmentId + " not found"));
    }

    private Doctor findDoctorByUser(Long userId) {
        return doctorRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));
    }

    private void saveOrConflict(Appointment appointment) {
        try {
            appointmentRepository.saveAndFlush(appointment);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateResourceException("This slot was just booked. Please pick another.");
        }
    }

    private void notifyBoth(Appointment appointment, NotificationType type, String verb) {
        String when = appointment.getAppointmentDate() + " at " + appointment.getStartTime();
        notificationService.notify(appointment.getPatient().getUser(), appointment, type,
                "Your appointment " + appointment.getAppointmentCode() + " with " + appointment.getDoctor().getFullName()
                        + " on " + when + " " + verb + ".");
        notificationService.notify(appointment.getDoctor().getUser(), appointment, type,
                "Appointment " + appointment.getAppointmentCode() + " with " + appointment.getPatient().getFullName()
                        + " on " + when + " " + verb + ".");
    }

    private String generateCode(LocalDate date) {
        String random = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return "APT-" + date.format(CODE_DATE) + "-" + random;
    }
}