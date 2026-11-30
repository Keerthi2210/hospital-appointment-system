package com.hams.service;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hams.dto.request.AvailabilityRequest;
import com.hams.dto.request.BlockedDateRequest;
import com.hams.dto.response.AvailabilityResponse;
import com.hams.dto.response.BlockedDateResponse;
import com.hams.entity.BlockedDate;
import com.hams.entity.Doctor;
import com.hams.entity.DoctorAvailability;
import com.hams.exception.BusinessRuleException;
import com.hams.exception.DuplicateResourceException;
import com.hams.exception.ResourceNotFoundException;
import com.hams.repository.BlockedDateRepository;
import com.hams.repository.DoctorAvailabilityRepository;
import com.hams.repository.DoctorRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AvailabilityService {

    private static final Set<Integer> ALLOWED_DURATIONS = Set.of(10, 15, 20, 30, 45, 60);

    private final DoctorRepository doctorRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final BlockedDateRepository blockedDateRepository;

    // ---------- Weekly schedule ----------

    @Transactional
    public AvailabilityResponse addAvailability(Long userId, AvailabilityRequest request) {
        Doctor doctor = currentDoctor(userId);
        validateSchedule(request);
        if (availabilityRepository.existsByDoctorIdAndDayOfWeek(doctor.getId(), request.dayOfWeek())) {
            throw new DuplicateResourceException(
                    "You already have a schedule for " + request.dayOfWeek() + ". Update it instead.");
        }
        DoctorAvailability availability = new DoctorAvailability();
        availability.setDoctor(doctor);
        apply(availability, request);
        availabilityRepository.save(availability);
        return AvailabilityResponse.from(availability);
    }

    @Transactional(readOnly = true)
    public List<AvailabilityResponse> getMyAvailability(Long userId) {
        Doctor doctor = currentDoctor(userId);
        return availabilityRepository.findByDoctorId(doctor.getId()).stream()
                .sorted(Comparator.comparing(DoctorAvailability::getDayOfWeek))
                .map(AvailabilityResponse::from)
                .toList();
    }

    @Transactional
    public AvailabilityResponse updateAvailability(Long userId, Long availabilityId, AvailabilityRequest request) {
        Doctor doctor = currentDoctor(userId);
        DoctorAvailability availability = availabilityRepository.findByIdAndDoctorId(availabilityId, doctor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Schedule with id " + availabilityId + " not found"));
        validateSchedule(request);
        boolean dayChanged = availability.getDayOfWeek() != request.dayOfWeek();
        if (dayChanged && availabilityRepository.existsByDoctorIdAndDayOfWeek(doctor.getId(), request.dayOfWeek())) {
            throw new DuplicateResourceException("You already have a schedule for " + request.dayOfWeek());
        }
        apply(availability, request);
        return AvailabilityResponse.from(availability);
    }

    @Transactional
    public void deleteAvailability(Long userId, Long availabilityId) {
        Doctor doctor = currentDoctor(userId);
        DoctorAvailability availability = availabilityRepository.findByIdAndDoctorId(availabilityId, doctor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Schedule with id " + availabilityId + " not found"));
        availabilityRepository.delete(availability);
    }

    // ---------- Leave days ----------

    @Transactional
    public BlockedDateResponse addBlockedDate(Long userId, BlockedDateRequest request) {
        Doctor doctor = currentDoctor(userId);
        if (blockedDateRepository.existsByDoctorIdAndBlockedDate(doctor.getId(), request.blockedDate())) {
            throw new DuplicateResourceException(request.blockedDate() + " is already marked as leave");
        }
        BlockedDate blockedDate = new BlockedDate();
        blockedDate.setDoctor(doctor);
        blockedDate.setBlockedDate(request.blockedDate());
        blockedDate.setReason(request.reason());
        blockedDateRepository.save(blockedDate);
        return BlockedDateResponse.from(blockedDate);
    }

    @Transactional(readOnly = true)
    public List<BlockedDateResponse> getMyUpcomingBlockedDates(Long userId) {
        Doctor doctor = currentDoctor(userId);
        return blockedDateRepository
                .findByDoctorIdAndBlockedDateGreaterThanEqualOrderByBlockedDateAsc(doctor.getId(), LocalDate.now())
                .stream()
                .map(BlockedDateResponse::from)
                .toList();
    }

    @Transactional
    public void deleteBlockedDate(Long userId, Long blockId) {
        Doctor doctor = currentDoctor(userId);
        BlockedDate blockedDate = blockedDateRepository.findByIdAndDoctorId(blockId, doctor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Leave day with id " + blockId + " not found"));
        blockedDateRepository.delete(blockedDate);
    }

    // ---------- Helpers ----------

    private Doctor currentDoctor(Long userId) {
        return doctorRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));
    }

    private void validateSchedule(AvailabilityRequest request) {
        if (!request.endTime().isAfter(request.startTime())) {
            throw new BusinessRuleException("End time must be after start time");
        }
        if (!ALLOWED_DURATIONS.contains(request.slotDurationMinutes())) {
            throw new BusinessRuleException("Slot duration must be one of " + ALLOWED_DURATIONS.stream().sorted().toList() + " minutes");
        }
        long windowMinutes = Duration.between(request.startTime(), request.endTime()).toMinutes();
        if (windowMinutes < request.slotDurationMinutes()) {
            throw new BusinessRuleException("The working window is shorter than one slot");
        }
    }

    private void apply(DoctorAvailability availability, AvailabilityRequest request) {
        availability.setDayOfWeek(request.dayOfWeek());
        availability.setStartTime(request.startTime());
        availability.setEndTime(request.endTime());
        availability.setSlotDurationMinutes(request.slotDurationMinutes());
    }
}