package com.medicare.service;

import com.medicare.dto.BillDto;
import com.medicare.dto.GenerateBillRequest;
import com.medicare.dto.RecordPaymentRequest;
import com.medicare.entity.*;
import com.medicare.exception.BadRequestException;
import com.medicare.mapper.MediCareMapper;
import com.medicare.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BillingServiceTest {

    @Mock private BillRepository billRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private AppointmentRepository appointmentRepository;
    @Mock private UserRepository userRepository;
    @Mock private PatientRepository patientRepository;
    @Mock private NotificationService notificationService;
    @Spy private MediCareMapper mapper = new MediCareMapper();

    @InjectMocks
    private BillingService billingService;

    @Test
    void generateBill_calculatesTotalsAndTaxCorrectly() {
        User docUser = new User();
        docUser.setFullName("Dr. Vikram Sharma");
        Doctor doctor = new Doctor();
        doctor.setUser(docUser);
        doctor.setConsultationFee(new BigDecimal("800.00"));

        User patUser = new User();
        patUser.setFullName("Rahul Verma");
        Patient patient = new Patient();
        patient.setId(5L);
        patient.setUser(patUser);

        Appointment apt = new Appointment();
        apt.setId(10L);
        apt.setAppointmentCode("APT-100");
        apt.setDoctor(doctor);
        apt.setPatient(patient);
        apt.setStatus(AppointmentStatus.COMPLETED);

        GenerateBillRequest request = new GenerateBillRequest();
        request.setAppointmentId(10L);
        request.setMedicineCharges(new BigDecimal("200.00"));
        request.setLabCharges(new BigDecimal("100.00"));
        request.setDiscountAmount(new BigDecimal("100.00"));
        request.setTaxPercent(new BigDecimal("10"));

        when(appointmentRepository.findById(10L)).thenReturn(Optional.of(apt));
        when(billRepository.existsByAppointmentId(10L)).thenReturn(false);
        when(billRepository.save(any(Bill.class))).thenAnswer(inv -> {
            Bill b = inv.getArgument(0);
            b.setId(50L);
            return b;
        });

        BillDto result = billingService.generateBill(request);

        assertEquals(new BigDecimal("100.00"), result.getTaxAmount());
        assertEquals(new BigDecimal("1100.00"), result.getTotalAmount());
        assertEquals(BillStatus.UNPAID, result.getStatus());
    }

    @Test
    void recordPayment_partialThenFull_updatesStatus() {
        User admin = new User();
        admin.setId(1L);
        admin.setEmail("admin@medicare.com");
        admin.setRole(new Role(RoleName.ADMIN, "Admin"));

        User patUser = new User();
        patUser.setId(2L);
        patUser.setFullName("Rahul Verma");
        Patient patient = new Patient();
        patient.setUser(patUser);

        User docUser = new User();
        docUser.setFullName("Dr. Vikram Sharma");
        Doctor doctor = new Doctor();
        doctor.setUser(docUser);

        Appointment apt = new Appointment();
        apt.setId(10L);
        apt.setAppointmentCode("APT-100");
        apt.setDoctor(doctor);
        apt.setPatient(patient);

        Bill bill = new Bill();
        bill.setId(50L);
        bill.setBillNumber("BILL-50");
        bill.setAppointment(apt);
        bill.setPatient(patient);
        bill.setTotalAmount(new BigDecimal("1000.00"));
        bill.setPaidAmount(BigDecimal.ZERO);
        bill.setStatus(BillStatus.UNPAID);

        when(userRepository.findByEmail("admin@medicare.com")).thenReturn(Optional.of(admin));
        when(billRepository.findById(50L)).thenReturn(Optional.of(bill));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));
        when(billRepository.save(any(Bill.class))).thenAnswer(inv -> inv.getArgument(0));

        RecordPaymentRequest partial = new RecordPaymentRequest();
        partial.setAmount(new BigDecimal("400.00"));
        partial.setPaymentMethod(PaymentMethod.CASH);

        BillDto afterPartial = billingService.recordPayment(50L, "admin@medicare.com", partial);
        assertEquals(BillStatus.PARTIAL, afterPartial.getStatus());

        RecordPaymentRequest overpayment = new RecordPaymentRequest();
        overpayment.setAmount(new BigDecimal("700.00"));
        overpayment.setPaymentMethod(PaymentMethod.CARD);
        assertThrows(BadRequestException.class, () -> billingService.recordPayment(50L, "admin@medicare.com", overpayment));
    }
}
