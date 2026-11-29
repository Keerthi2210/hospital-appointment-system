package com.hams.dto.response;

import java.math.BigDecimal;

import com.hams.entity.AccountStatus;
import com.hams.entity.Doctor;

public record DoctorResponse(
        Long doctorId,
        String fullName,
        String email,
        Long specializationId,
        String specializationName,
        String qualification,
        Integer experienceYears,
        BigDecimal consultationFee,
        boolean active
) {

    public static DoctorResponse from(Doctor doctor) {
        return new DoctorResponse(
                doctor.getId(),
                doctor.getFullName(),
                doctor.getUser().getEmail(),
                doctor.getSpecialization().getId(),
                doctor.getSpecialization().getName(),
                doctor.getQualification(),
                doctor.getExperienceYears(),
                doctor.getConsultationFee(),
                doctor.getUser().getAccountStatus() == AccountStatus.ACTIVE
        );
    }
}