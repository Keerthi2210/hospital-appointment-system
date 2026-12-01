package com.hams.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hams.dto.response.AdminPatientResponse;
import com.hams.dto.response.PageResponse;
import com.hams.entity.AccountStatus;
import com.hams.entity.Appointment;
import com.hams.entity.AppointmentStatus;
import com.hams.entity.NotificationType;
import com.hams.entity.Patient;
import com.hams.exception.ResourceNotFoundException;
import com.hams.repository.AppointmentRepository;
import com.hams.repository.PatientRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminPatientService {

    private static final int MAX_PAGE_SIZE = 50;

    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final NotificationService notificationService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<AdminPatientResponse> search(String search, int page, int size) {
        String term = (search == null || search.isBlank()) ? null : search.trim();
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by("fullName"));
        return PageResponse.from(patientRepository.search(term, pageable).map(AdminPatientResponse::from));
    }

    @Transactional
    public AdminPatientResponse changeStatus(Long patientId, AccountStatus status) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient with id " + patientId + " not found"));
        AccountStatus previous = patient.getUser().getAccountStatus();
        patient.getUser().setAccountStatus(status);

        if (previous == AccountStatus.ACTIVE && status == AccountStatus.INACTIVE) {
            List<Appointment> future = appointmentRepository.findFutureConfirmedForPatient(
                    patient.getId(), AppointmentStatus.CONFIRMED, LocalDate.now(clock), LocalTime.now(clock));
            for (Appointment appointment : future) {
                appointment.setStatus(AppointmentStatus.CANCELLED);
                notificationService.notify(appointment.getDoctor().getUser(), appointment,
                        NotificationType.APPOINTMENT_CANCELLED,
                        "Appointment " + appointment.getAppointmentCode() + " with " + patient.getFullName()
                                + " on " + appointment.getAppointmentDate() + " at " + appointment.getStartTime()
                                + " was cancelled because the patient account was deactivated.");
            }
        }
        return AdminPatientResponse.from(patient);
    }
}
