package com.hams.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.hams.entity.Appointment;
import com.hams.entity.AppointmentStatus;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByDoctorIdAndAppointmentDateAndStatus(Long doctorId, LocalDate date, AppointmentStatus status);

    Optional<Appointment> findByIdAndPatientUserId(Long id, Long userId);

    Optional<Appointment> findByIdAndDoctorId(Long id, Long doctorId);

    @Query("""
            SELECT COUNT(a) > 0 FROM Appointment a
            WHERE a.patient.id = :patientId
              AND a.id <> :excludeId
              AND a.appointmentDate = :date
              AND a.status = :status
              AND a.startTime < :endTime
              AND :startTime < a.endTime
            """)
    boolean existsPatientOverlap(@Param("patientId") Long patientId,
                                 @Param("excludeId") Long excludeId,
                                 @Param("date") LocalDate date,
                                 @Param("startTime") LocalTime startTime,
                                 @Param("endTime") LocalTime endTime,
                                 @Param("status") AppointmentStatus status);

    @Query("""
            SELECT a FROM Appointment a
            JOIN FETCH a.doctor d
            JOIN FETCH d.specialization
            JOIN FETCH a.patient p
            WHERE p.id = :patientId
              AND a.status = :confirmed
              AND (a.appointmentDate > :today OR (a.appointmentDate = :today AND a.startTime > :now))
            ORDER BY a.appointmentDate ASC, a.startTime ASC
            """)
    List<Appointment> findUpcomingForPatient(@Param("patientId") Long patientId,
                                             @Param("confirmed") AppointmentStatus confirmed,
                                             @Param("today") LocalDate today,
                                             @Param("now") LocalTime now);

    @Query("""
            SELECT a FROM Appointment a
            JOIN FETCH a.doctor d
            JOIN FETCH d.specialization
            JOIN FETCH a.patient p
            WHERE p.id = :patientId
              AND (a.status <> :confirmed
                   OR a.appointmentDate < :today
                   OR (a.appointmentDate = :today AND a.startTime <= :now))
            ORDER BY a.appointmentDate DESC, a.startTime DESC
            """)
    List<Appointment> findPastForPatient(@Param("patientId") Long patientId,
                                         @Param("confirmed") AppointmentStatus confirmed,
                                         @Param("today") LocalDate today,
                                         @Param("now") LocalTime now);

    @Query("""
            SELECT a FROM Appointment a
            JOIN FETCH a.patient p
            JOIN FETCH a.doctor d
            JOIN FETCH d.specialization
            WHERE d.id = :doctorId
              AND (:date IS NULL OR a.appointmentDate = :date)
              AND (:status IS NULL OR a.status = :status)
            ORDER BY a.appointmentDate ASC, a.startTime ASC
            """)
    List<Appointment> findForDoctor(@Param("doctorId") Long doctorId,
                                    @Param("date") LocalDate date,
                                    @Param("status") AppointmentStatus status);

    @Query("""
            SELECT a FROM Appointment a
            JOIN FETCH a.patient p
            JOIN FETCH p.user
            WHERE a.doctor.id = :doctorId
              AND a.status = :confirmed
              AND (a.appointmentDate > :today OR (a.appointmentDate = :today AND a.startTime > :now))
            """)
    List<Appointment> findFutureConfirmedForDoctor(@Param("doctorId") Long doctorId,
                                                   @Param("confirmed") AppointmentStatus confirmed,
                                                   @Param("today") LocalDate today,
                                                   @Param("now") LocalTime now);
}