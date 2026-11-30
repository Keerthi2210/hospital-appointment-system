package com.hams.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.hams.entity.BlockedDate;

public interface BlockedDateRepository extends JpaRepository<BlockedDate, Long> {

    List<BlockedDate> findByDoctorIdAndBlockedDateGreaterThanEqualOrderByBlockedDateAsc(Long doctorId, LocalDate from);

    boolean existsByDoctorIdAndBlockedDate(Long doctorId, LocalDate blockedDate);

    Optional<BlockedDate> findByIdAndDoctorId(Long id, Long doctorId);
}