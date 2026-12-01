package com.hams.dto.response;

import com.hams.entity.AccountStatus;
import com.hams.entity.Patient;

public record AdminPatientResponse(
        Long patientId,
        Long userId,
        String fullName,
        String email,
        String phone,
        boolean active
) {

    public static AdminPatientResponse from(Patient patient) {
        return new AdminPatientResponse(
                patient.getId(),
                patient.getUser().getId(),
                patient.getFullName(),
                patient.getUser().getEmail(),
                patient.getPhone(),
                patient.getUser().getAccountStatus() == AccountStatus.ACTIVE);
    }
}