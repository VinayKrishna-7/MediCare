package com.medicare.repository;

import com.medicare.entity.Appointment;
import com.medicare.entity.AppointmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    boolean existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNot(
            Long doctorId,
            LocalDate appointmentDate,
            LocalTime appointmentTime,
            AppointmentStatus excludedStatus
    );

    boolean existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNotAndIdNot(
            Long doctorId,
            LocalDate appointmentDate,
            LocalTime appointmentTime,
            AppointmentStatus excludedStatus,
            Long excludedId
    );

    List<Appointment> findByDoctorIdAndAppointmentDateAndStatusNot(
            Long doctorId,
            LocalDate appointmentDate,
            AppointmentStatus excludedStatus
    );

    @Query("""
        SELECT a FROM Appointment a
        WHERE (:patientId IS NULL OR a.patient.id = :patientId)
          AND (:doctorId IS NULL OR a.doctor.id = :doctorId)
          AND (:status IS NULL OR a.status = :status)
          AND (:date IS NULL OR a.appointmentDate = :date)
        """)
    Page<Appointment> searchAppointments(
            @Param("patientId") Long patientId,
            @Param("doctorId") Long doctorId,
            @Param("status") AppointmentStatus status,
            @Param("date") LocalDate date,
            Pageable pageable
    );

    long countByAppointmentDate(LocalDate date);
    long countByStatus(AppointmentStatus status);
    long countByDoctorIdAndStatus(Long doctorId, AppointmentStatus status);
    long countByPatientIdAndStatus(Long patientId, AppointmentStatus status);
}
