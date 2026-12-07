package com.medicare.controller;

import com.medicare.dto.*;
import com.medicare.entity.AppointmentStatus;
import com.medicare.service.AppointmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/appointments")
@Tag(name = "Appointments", description = "Appointment booking, rescheduling, cancellation, and history")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('PATIENT', 'RECEPTIONIST', 'ADMIN')")
    @Operation(summary = "Book a new appointment (prevents double booking)")
    public ResponseEntity<AppointmentDto> book(
            Authentication authentication,
            @Valid @RequestBody BookAppointmentRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(appointmentService.bookAppointment(authentication.getName(), request));
    }

    @GetMapping
    @Operation(summary = "List appointments scoped to current user role with pagination and filtering")
    public ResponseEntity<PagedResponse<AppointmentDto>> list(
            Authentication authentication,
            @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(
                appointmentService.getAppointments(authentication.getName(), status, date, page, size)
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get appointment details by ID")
    public ResponseEntity<AppointmentDto> getById(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(appointmentService.getById(id, authentication.getName()));
    }

    @PutMapping("/{id}/reschedule")
    @Operation(summary = "Reschedule an appointment to a new date and time")
    public ResponseEntity<AppointmentDto> reschedule(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody RescheduleAppointmentRequest request
    ) {
        return ResponseEntity.ok(appointmentService.rescheduleAppointment(id, authentication.getName(), request));
    }

    @PutMapping("/{id}/cancel")
    @Operation(summary = "Cancel an appointment")
    public ResponseEntity<AppointmentDto> cancel(
            @PathVariable Long id,
            Authentication authentication,
            @RequestBody(required = false) CancelAppointmentRequest request
    ) {
        return ResponseEntity.ok(appointmentService.cancelAppointment(id, authentication.getName(), request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'RECEPTIONIST')")
    @Operation(summary = "Update appointment status")
    public ResponseEntity<AppointmentDto> updateStatus(
            @PathVariable Long id,
            Authentication authentication,
            @Valid @RequestBody UpdateAppointmentStatusRequest request
    ) {
        return ResponseEntity.ok(appointmentService.updateStatus(id, authentication.getName(), request));
    }

    @PostMapping("/{id}/reminder")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Send an appointment reminder notification to the patient")
    public ResponseEntity<Map<String, String>> sendReminder(@PathVariable Long id) {
        appointmentService.sendReminder(id);
        return ResponseEntity.ok(Map.of("message", "Appointment reminder sent"));
    }
}
