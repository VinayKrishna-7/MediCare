package com.medicare.controller;

import com.medicare.dto.CreatePrescriptionRequest;
import com.medicare.dto.PagedResponse;
import com.medicare.dto.PrescriptionDto;
import com.medicare.service.PrescriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/prescriptions")
@Tag(name = "Prescriptions", description = "Digital prescriptions and medicines")
public class PrescriptionController {

    private final PrescriptionService prescriptionService;

    public PrescriptionController(PrescriptionService prescriptionService) {
        this.prescriptionService = prescriptionService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    @Operation(summary = "Create a prescription for an appointment")
    public ResponseEntity<PrescriptionDto> create(
            Authentication authentication,
            @Valid @RequestBody CreatePrescriptionRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(prescriptionService.createPrescription(authentication.getName(), request));
    }

    @GetMapping
    @Operation(summary = "List prescriptions scoped to the authenticated user")
    public ResponseEntity<PagedResponse<PrescriptionDto>> list(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(prescriptionService.getPrescriptions(authentication.getName(), page, size));
    }

    @GetMapping("/appointment/{appointmentId}")
    @Operation(summary = "Get prescription by appointment ID")
    public ResponseEntity<PrescriptionDto> getByAppointment(
            @PathVariable Long appointmentId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(prescriptionService.getByAppointmentId(appointmentId, authentication.getName()));
    }
}
