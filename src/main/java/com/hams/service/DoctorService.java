package com.hams.service;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hams.dto.request.CreateDoctorRequest;
import com.hams.dto.request.UpdateDoctorRequest;
import com.hams.dto.response.DoctorResponse;
import com.hams.dto.response.PageResponse;
import com.hams.entity.AccountStatus;
import com.hams.entity.Doctor;
import com.hams.entity.Role;
import com.hams.entity.Specialization;
import com.hams.entity.User;
import com.hams.exception.DuplicateResourceException;
import com.hams.exception.ResourceNotFoundException;
import com.hams.repository.DoctorRepository;
import com.hams.repository.SpecializationRepository;
import com.hams.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DoctorService {

    private static final int MAX_PAGE_SIZE = 50;

    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final SpecializationRepository specializationRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public DoctorResponse create(CreateDoctorRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("An account with this email already exists");
        }
        Specialization specialization = findSpecialization(request.specializationId());

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.DOCTOR);
        user.setAccountStatus(AccountStatus.ACTIVE);
        userRepository.save(user);

        Doctor doctor = new Doctor();
        doctor.setUser(user);
        doctor.setFullName(request.fullName().trim());
        doctor.setSpecialization(specialization);
        doctor.setQualification(request.qualification());
        doctor.setExperienceYears(request.experienceYears());
        doctor.setConsultationFee(request.consultationFee());
        doctorRepository.save(doctor);

        return DoctorResponse.from(doctor);
    }

    @Transactional
    public DoctorResponse update(Long doctorId, UpdateDoctorRequest request) {
        Doctor doctor = findDoctor(doctorId);
        doctor.setFullName(request.fullName().trim());
        doctor.setSpecialization(findSpecialization(request.specializationId()));
        doctor.setQualification(request.qualification());
        doctor.setExperienceYears(request.experienceYears());
        doctor.setConsultationFee(request.consultationFee());
        return DoctorResponse.from(doctor);
    }

    @Transactional
    public DoctorResponse changeStatus(Long doctorId, AccountStatus status) {
        Doctor doctor = findDoctor(doctorId);
        doctor.getUser().setAccountStatus(status);
        // Day 9: when deactivated, also cancel this doctor's future appointments and notify patients.
        return DoctorResponse.from(doctor);
    }

    @Transactional(readOnly = true)
    public PageResponse<DoctorResponse> searchActive(String name, Long specializationId, int page, int size) {
        String nameFilter = (name == null || name.isBlank()) ? null : name.trim();
        return PageResponse.from(
                doctorRepository.search(AccountStatus.ACTIVE, nameFilter, specializationId, pageable(page, size))
                        .map(DoctorResponse::from));
    }

    @Transactional(readOnly = true)
    public List<DoctorResponse> findActiveBySpecializationName(String specializationName) {
        return doctorRepository.findBySpecializationName(AccountStatus.ACTIVE, specializationName.trim())
                .stream()
                .map(DoctorResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DoctorResponse getActiveById(Long doctorId) {
        Doctor doctor = findDoctor(doctorId);
        if (doctor.getUser().getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ResourceNotFoundException("Doctor with id " + doctorId + " not found");
        }
        return DoctorResponse.from(doctor);
    }

    @Transactional(readOnly = true)
    public PageResponse<DoctorResponse> listAll(int page, int size) {
        return PageResponse.from(
                doctorRepository.findAllWithDetails(pageable(page, size)).map(DoctorResponse::from));
    }

    @Transactional(readOnly = true)
    public DoctorResponse getByUserId(Long userId) {
        Doctor doctor = doctorRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));
        return DoctorResponse.from(doctor);
    }

    private Doctor findDoctor(Long doctorId) {
        return doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor with id " + doctorId + " not found"));
    }

    private Specialization findSpecialization(Long specializationId) {
        return specializationRepository.findById(specializationId)
                .orElseThrow(() -> new ResourceNotFoundException("Specialization with id " + specializationId + " not found"));
    }

    private Pageable pageable(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        return PageRequest.of(safePage, safeSize, Sort.by("fullName"));
    }
}