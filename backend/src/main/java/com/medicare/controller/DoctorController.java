package com.medicare.controller;

import com.medicare.dto.*;
import com.medicare.service.DoctorService;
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

@RestController
@RequestMapping("/api/doctors")
@Tag(name = "Doctors", description = "Doctor directory, profiles, and availability slots")
public class DoctorController {

    private final DoctorService doctorService;

    public DoctorController(DoctorService doctorService) {
        this.doctorService = doctorService;
    }

    @GetMapping
    @Operation(summary = "Search doctors with pagination and sorting")
    public ResponseEntity<PagedResponse<DoctorDto>> searchDoctors(
            @RequestParam(required = false) Long specializationId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "true") boolean availableOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir
    ) {
        return ResponseEntity.ok(
                doctorService.searchDoctors(specializationId, keyword, availableOnly, page, size, sortBy, sortDir)
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get doctor profile by ID")
    public ResponseEntity<DoctorDto> getDoctorById(@PathVariable Long id) {
        return ResponseEntity.ok(doctorService.getDoctorById(id));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('DOCTOR')")
    @Operation(summary = "Get logged-in doctor's profile")
    public ResponseEntity<DoctorDto> getMyProfile(Authentication authentication) {
        return ResponseEntity.ok(doctorService.getMyProfile(authentication.getName()));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Register a new doctor (Admin only)")
    public ResponseEntity<DoctorDto> createDoctor(@Valid @RequestBody CreateDoctorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(doctorService.createDoctor(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR')")
    @Operation(summary = "Update doctor profile")
    public ResponseEntity<DoctorDto> updateDoctor(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDoctorRequest request
    ) {
        return ResponseEntity.ok(doctorService.updateDoctor(id, request));
    }

    @PutMapping("/{id}/availability")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Configure doctor availability for a day of week")
    public ResponseEntity<DoctorAvailabilityDto> setAvailability(
            @PathVariable Long id,
            @Valid @RequestBody AvailabilityRequest request
    ) {
        return ResponseEntity.ok(doctorService.upsertAvailability(id, request));
    }

    @PutMapping("/me/availability")
    @PreAuthorize("hasRole('DOCTOR')")
    @Operation(summary = "Doctor updates own availability for a day of week")
    public ResponseEntity<DoctorAvailabilityDto> setMyAvailability(
            Authentication authentication,
            @Valid @RequestBody AvailabilityRequest request
    ) {
        return ResponseEntity.ok(doctorService.upsertMyAvailability(authentication.getName(), request));
    }

    @GetMapping("/{id}/slots")
    @Operation(summary = "Get available booking slots for a doctor on a given date")
    public ResponseEntity<AvailableSlotsResponse> getAvailableSlots(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return ResponseEntity.ok(doctorService.getAvailableSlots(id, date));
    }
}
