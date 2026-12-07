package com.medicare.repository;

import com.medicare.entity.Doctor;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    Optional<Doctor> findByUserId(Long userId);
    Optional<Doctor> findByUserEmail(String email);
    boolean existsByLicenseNumber(String licenseNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM Doctor d WHERE d.id = :id")
    Optional<Doctor> findByIdForUpdate(@Param("id") Long id);

    @Query("""
        SELECT d FROM Doctor d
        JOIN d.user u
        JOIN d.specialization s
        WHERE (:specializationId IS NULL OR s.id = :specializationId)
          AND (:availableOnly = FALSE OR (d.availableForBooking = TRUE AND u.active = TRUE))
          AND (:keyword IS NULL OR :keyword = '' OR
               LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(d.qualification) LIKE LOWER(CONCAT('%', :keyword, '%')))
        """)
    Page<Doctor> searchDoctors(
            @Param("specializationId") Long specializationId,
            @Param("keyword") String keyword,
            @Param("availableOnly") boolean availableOnly,
            Pageable pageable
    );
}
