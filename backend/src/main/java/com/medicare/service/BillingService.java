package com.medicare.service;

import com.medicare.dto.BillDto;
import com.medicare.dto.GenerateBillRequest;
import com.medicare.dto.PagedResponse;
import com.medicare.dto.RecordPaymentRequest;
import com.medicare.entity.*;
import com.medicare.exception.BadRequestException;
import com.medicare.exception.ConflictException;
import com.medicare.exception.ResourceNotFoundException;
import com.medicare.mapper.MediCareMapper;
import com.medicare.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Service
public class BillingService {

    private final BillRepository billRepository;
    private final PaymentRepository paymentRepository;
    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final NotificationService notificationService;
    private final MediCareMapper mapper;

    public BillingService(
            BillRepository billRepository,
            PaymentRepository paymentRepository,
            AppointmentRepository appointmentRepository,
            UserRepository userRepository,
            PatientRepository patientRepository,
            NotificationService notificationService,
            MediCareMapper mapper
    ) {
        this.billRepository = billRepository;
        this.paymentRepository = paymentRepository;
        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.notificationService = notificationService;
        this.mapper = mapper;
    }

    @Transactional
    public BillDto generateBill(GenerateBillRequest request) {
        Appointment appointment = appointmentRepository.findById(request.getAppointmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new BadRequestException("Cannot generate a bill for a cancelled appointment");
        }
        if (billRepository.existsByAppointmentId(appointment.getId())) {
            throw new ConflictException("A bill has already been generated for this appointment");
        }

        BigDecimal consultationFee = appointment.getDoctor().getConsultationFee();
        BigDecimal medicineCharges = safeAmount(request.getMedicineCharges());
        BigDecimal labCharges = safeAmount(request.getLabCharges());
        BigDecimal discount = safeAmount(request.getDiscountAmount());
        BigDecimal taxPercent = safeAmount(request.getTaxPercent());

        BigDecimal subtotal = consultationFee.add(medicineCharges).add(labCharges);
        if (discount.compareTo(subtotal) > 0) {
            throw new BadRequestException("Discount cannot exceed subtotal");
        }
        BigDecimal taxable = subtotal.subtract(discount);
        BigDecimal taxAmount = taxable.multiply(taxPercent)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = taxable.add(taxAmount).setScale(2, RoundingMode.HALF_UP);

        Bill bill = new Bill();
        bill.setBillNumber("BILL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        bill.setAppointment(appointment);
        bill.setPatient(appointment.getPatient());
        bill.setConsultationFee(consultationFee);
        bill.setMedicineCharges(medicineCharges);
        bill.setLabCharges(labCharges);
        bill.setDiscountAmount(discount);
        bill.setTaxAmount(taxAmount);
        bill.setTotalAmount(totalAmount);
        bill.setPaidAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        bill.setStatus(totalAmount.compareTo(BigDecimal.ZERO) == 0 ? BillStatus.PAID : BillStatus.UNPAID);

        Bill saved = billRepository.save(bill);

        notificationService.send(
                appointment.getPatient().getUser(),
                "Invoice Generated",
                String.format("Bill %s for appointment %s has been generated. Total due: ₹%s.",
                        saved.getBillNumber(), appointment.getAppointmentCode(), saved.getTotalAmount()),
                NotificationType.BILL_GENERATED
        );

        return mapper.toBillDto(saved);
    }

    @Transactional
    public BillDto recordPayment(Long billId, String callerEmail, RecordPaymentRequest request) {
        User caller = getUserByEmail(callerEmail);
        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found with id: " + billId));

        if (caller.getRole().getName() == RoleName.PATIENT
                && !bill.getPatient().getUser().getId().equals(caller.getId())) {
            throw new AccessDeniedException("You can only pay your own bills");
        }

        if (bill.getStatus() == BillStatus.PAID) {
            throw new BadRequestException("Bill is already fully paid");
        }

        BigDecimal remaining = bill.getTotalAmount().subtract(bill.getPaidAmount());
        if (request.getAmount().compareTo(remaining) > 0) {
            throw new BadRequestException("Payment amount exceeds remaining balance of ₹" + remaining);
        }

        Payment payment = new Payment();
        payment.setBill(bill);
        payment.setAmount(request.getAmount().setScale(2, RoundingMode.HALF_UP));
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setTransactionReference("TXN-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase());
        payment.setStatus("SUCCESS");
        payment.setNotes(request.getNotes());
        paymentRepository.save(payment);

        BigDecimal newPaid = bill.getPaidAmount().add(payment.getAmount());
        bill.setPaidAmount(newPaid);
        bill.setStatus(newPaid.compareTo(bill.getTotalAmount()) >= 0 ? BillStatus.PAID : BillStatus.PARTIAL);
        bill.getPayments().add(payment);

        Bill saved = billRepository.save(bill);

        notificationService.send(
                bill.getPatient().getUser(),
                "Payment Received",
                String.format("Payment of ₹%s received for bill %s (%s).",
                        payment.getAmount(), saved.getBillNumber(), payment.getTransactionReference()),
                NotificationType.PAYMENT_RECEIVED
        );

        return mapper.toBillDto(saved);
    }

    public BillDto getBillById(Long billId, String callerEmail) {
        User caller = getUserByEmail(callerEmail);
        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found with id: " + billId));
        verifyBillAccess(caller, bill);
        return mapper.toBillDto(bill);
    }

    public BillDto getBillByAppointmentId(Long appointmentId, String callerEmail) {
        User caller = getUserByEmail(callerEmail);
        Bill bill = billRepository.findByAppointmentId(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found for appointment: " + appointmentId));
        verifyBillAccess(caller, bill);
        return mapper.toBillDto(bill);
    }

    public PagedResponse<BillDto> getBills(String callerEmail, BillStatus status, int page, int size) {
        User caller = getUserByEmail(callerEmail);
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "generatedAt"));

        Page<BillDto> result;
        if (caller.getRole().getName() == RoleName.PATIENT) {
            Patient patient = patientRepository.findByUserId(caller.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
            result = billRepository.findByPatientId(patient.getId(), pageable).map(mapper::toBillDto);
        } else if (status != null) {
            result = billRepository.findByStatus(status, pageable).map(mapper::toBillDto);
        } else {
            result = billRepository.findAll(pageable).map(mapper::toBillDto);
        }
        return PagedResponse.from(result);
    }

    private void verifyBillAccess(User caller, Bill bill) {
        RoleName role = caller.getRole().getName();
        if (role == RoleName.PATIENT && !bill.getPatient().getUser().getId().equals(caller.getId())) {
            throw new AccessDeniedException("Cannot access another patient's bill");
        }
    }

    private BigDecimal safeAmount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : value.setScale(2, RoundingMode.HALF_UP);
    }

    private User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
