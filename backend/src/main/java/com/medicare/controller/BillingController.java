package com.medicare.controller;

import com.medicare.dto.BillDto;
import com.medicare.dto.GenerateBillRequest;
import com.medicare.dto.PagedResponse;
import com.medicare.dto.RecordPaymentRequest;
import com.medicare.entity.BillStatus;
import com.medicare.service.BillingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bills")
@Tag(name = "Billing", description = "Consultation bills and payment tracking")
public class BillingController {

    private final BillingService billingService;

    public BillingController(BillingService billingService) {
        this.billingService = billingService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'DOCTOR')")
    @Operation(summary = "Generate a bill for an appointment")
    public ResponseEntity<BillDto> generateBill(@Valid @RequestBody GenerateBillRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(billingService.generateBill(request));
    }

    @GetMapping
    @Operation(summary = "List bills scoped to current user")
    public ResponseEntity<PagedResponse<BillDto>> listBills(
            Authentication authentication,
            @RequestParam(required = false) BillStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(billingService.getBills(authentication.getName(), status, page, size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get bill details by ID")
    public ResponseEntity<BillDto> getById(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(billingService.getBillById(id, authentication.getName()));
    }

    @GetMapping("/appointment/{appointmentId}")
    @Operation(summary = "Get bill by appointment ID")
    public ResponseEntity<BillDto> getByAppointment(
            @PathVariable Long appointmentId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(billingService.getBillByAppointmentId(appointmentId, authentication.getName()));
    }

    @PostMapping("/{id}/payments")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST', 'PATIENT')")
    @Operation(summary = "Record a payment against a bill")
    public ResponseEntity<BillDto> recordPayment(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody RecordPaymentRequest request
    ) {
        return ResponseEntity.ok(billingService.recordPayment(id, authentication.getName(), request));
    }
}
