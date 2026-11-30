package com.hams.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import com.hams.entity.Appointment;
import com.hams.entity.AppointmentStatus;

public record AppointmentResponse(
        Long appointmentId,
        String appointmentCode,
        Long doctorId,
        String doctorName,
        String specializationName,
        Long patientId,
        String patientName,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        AppointmentStatus status,
        String reason,
        BigDecimal consultationFee
) {

    public static AppointmentResponse from(Appointment appointment) {
        return new AppointmentResponse(
                appointment.getId(),
                appointment.getAppointmentCode(),
                appointment.getDoctor().getId(),
                appointment.getDoctor().getFullName(),
                appointment.getDoctor().getSpecialization().getName(),
                appointment.getPatient().getId(),
                appointment.getPatient().getFullName(),
                appointment.getAppointmentDate(),
                appointment.getStartTime(),
                appointment.getEndTime(),
                appointment.getStatus(),
                appointment.getReason(),
                appointment.getDoctor().getConsultationFee());
    }
}