package com.medicare.controller;

import com.medicare.dto.SpecializationDto;
import com.medicare.dto.SpecializationRequest;
import com.medicare.service.SpecializationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/specializations")
@Tag(name = "Specializations", description = "Medical departments and specializations")
public class SpecializationController {

    private final SpecializationService specializationService;

    public SpecializationController(SpecializationService specializationService) {
        this.specializationService = specializationService;
    }

    @GetMapping
    @Operation(summary = "List active specializations")
    public ResponseEntity<List<SpecializationDto>> getActive() {
        return ResponseEntity.ok(specializationService.getActiveSpecializations());
    }

    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List all specializations including inactive")
    public ResponseEntity<List<SpecializationDto>> getAll() {
        return ResponseEntity.ok(specializationService.getAllSpecializations());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new specialization")
    public ResponseEntity<SpecializationDto> create(@Valid @RequestBody SpecializationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(specializationService.createSpecialization(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update an existing specialization")
    public ResponseEntity<SpecializationDto> update(
            @PathVariable Long id,
            @Valid @RequestBody SpecializationRequest request
    ) {
        return ResponseEntity.ok(specializationService.updateSpecialization(id, request));
    }
}
