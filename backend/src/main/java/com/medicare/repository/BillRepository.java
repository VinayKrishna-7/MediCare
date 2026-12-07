package com.medicare.repository;

import com.medicare.entity.Bill;
import com.medicare.entity.BillStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.Optional;

public interface BillRepository extends JpaRepository<Bill, Long> {
    Optional<Bill> findByAppointmentId(Long appointmentId);
    boolean existsByAppointmentId(Long appointmentId);
    Page<Bill> findByPatientId(Long patientId, Pageable pageable);
    Page<Bill> findByStatus(BillStatus status, Pageable pageable);

    @Query("SELECT COALESCE(SUM(b.paidAmount), 0) FROM Bill b")
    BigDecimal sumTotalPaidAmount();

    @Query("SELECT COALESCE(SUM(b.totalAmount - b.paidAmount), 0) FROM Bill b WHERE b.status <> com.medicare.entity.BillStatus.PAID")
    BigDecimal sumPendingAmount();
}
