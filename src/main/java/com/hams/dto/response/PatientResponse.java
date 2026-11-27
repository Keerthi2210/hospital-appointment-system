package com.hams.dto.response;

import com.hams.entity.Gender;
import com.hams.entity.Patient;
import java.time.LocalDate;

public record PatientResponse(
        Long patientId,
        Long userId,
        String fullName,
        String email,
        String phone,
        LocalDate dateOfBirth,
        Gender gender
) {

    public static PatientResponse from(Patient patient) {
        return new PatientResponse(
                patient.getId(),
                patient.getUser().getId(),
                patient.getFullName(),
                patient.getUser().getEmail(),
                patient.getPhone(),
                patient.getDateOfBirth(),
                patient.getGender()
        );
    }
}