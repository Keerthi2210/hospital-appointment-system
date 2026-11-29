package com.hams.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hams.dto.request.RegisterPatientRequest;
import com.hams.dto.request.UpdatePatientProfileRequest;
import com.hams.dto.response.PatientResponse;
import com.hams.entity.AccountStatus;
import com.hams.entity.Patient;
import com.hams.entity.Role;
import com.hams.entity.User;
import com.hams.exception.DuplicateResourceException;
import com.hams.exception.ResourceNotFoundException;
import com.hams.repository.PatientRepository;
import com.hams.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PatientService {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public PatientResponse register(RegisterPatientRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("An account with this email already exists");
        }

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.PATIENT);
        user.setAccountStatus(AccountStatus.ACTIVE);
        userRepository.save(user);

        Patient patient = new Patient();
        patient.setUser(user);
        patient.setFullName(request.fullName().trim());
        patient.setPhone(request.phone());
        patient.setDateOfBirth(request.dateOfBirth());
        patient.setGender(request.gender());
        patientRepository.save(patient);

        return PatientResponse.from(patient);
    }

    @Transactional(readOnly = true)
    public PatientResponse getProfile(Long userId) {
        return PatientResponse.from(findByUserId(userId));
    }

    @Transactional
    public PatientResponse updateProfile(Long userId, UpdatePatientProfileRequest request) {
        Patient patient = findByUserId(userId);
        patient.setFullName(request.fullName().trim());
        patient.setPhone(request.phone());
        patient.setDateOfBirth(request.dateOfBirth());
        patient.setGender(request.gender());
        return PatientResponse.from(patient);
    }

    private Patient findByUserId(Long userId) {
        return patientRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
    }
}