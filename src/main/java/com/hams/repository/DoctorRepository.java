package com.hams.repository;

import com.hams.entity.AccountStatus;
import com.hams.entity.Doctor;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    Optional<Doctor> findByUserId(Long userId);

    @Query(value = """
            SELECT d FROM Doctor d
            JOIN FETCH d.user u
            JOIN FETCH d.specialization s
            WHERE u.accountStatus = :status
              AND (:name IS NULL OR LOWER(d.fullName) LIKE LOWER(CONCAT('%', :name, '%')))
              AND (:specializationId IS NULL OR s.id = :specializationId)
            """,
            countQuery = """
            SELECT COUNT(d) FROM Doctor d
            JOIN d.user u
            JOIN d.specialization s
            WHERE u.accountStatus = :status
              AND (:name IS NULL OR LOWER(d.fullName) LIKE LOWER(CONCAT('%', :name, '%')))
              AND (:specializationId IS NULL OR s.id = :specializationId)
            """)
    Page<Doctor> search(@Param("status") AccountStatus status,
                        @Param("name") String name,
                        @Param("specializationId") Long specializationId,
                        Pageable pageable);

    @Query("""
            SELECT d FROM Doctor d
            JOIN FETCH d.user u
            JOIN FETCH d.specialization s
            WHERE u.accountStatus = :status
              AND LOWER(s.name) = LOWER(:specializationName)
            ORDER BY d.fullName
            """)
    List<Doctor> findBySpecializationName(@Param("status") AccountStatus status,
                                          @Param("specializationName") String specializationName);

    @Query(value = "SELECT d FROM Doctor d JOIN FETCH d.user JOIN FETCH d.specialization",
            countQuery = "SELECT COUNT(d) FROM Doctor d")
    Page<Doctor> findAllWithDetails(Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM Doctor d WHERE d.id = :id")
    Optional<Doctor> findByIdForUpdate(@Param("id") Long id);
}