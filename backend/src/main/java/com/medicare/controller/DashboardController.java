package com.medicare.controller;

import com.medicare.dto.CreateUserRequest;
import com.medicare.dto.DashboardStatsDto;
import com.medicare.dto.PagedResponse;
import com.medicare.dto.UserSummaryDto;
import com.medicare.entity.RoleName;
import com.medicare.service.AdminDashboardService;
import com.medicare.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin Dashboard", description = "Hospital statistics and user management")
public class DashboardController {

    private final AdminDashboardService dashboardService;
    private final AuthService authService;

    public DashboardController(AdminDashboardService dashboardService, AuthService authService) {
        this.dashboardService = dashboardService;
        this.authService = authService;
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Get hospital-wide KPIs and appointment/revenue statistics")
    public ResponseEntity<DashboardStatsDto> getStats() {
        return ResponseEntity.ok(dashboardService.getStats());
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List hospital users with optional role filter")
    public ResponseEntity<PagedResponse<UserSummaryDto>> listUsers(
            @RequestParam(required = false) RoleName role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(dashboardService.listUsers(role, page, size));
    }

    @PostMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create an Admin, Receptionist, or Patient account")
    public ResponseEntity<UserSummaryDto> createUser(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.createUserByAdmin(request));
    }

    @PatchMapping("/users/{id}/toggle-active")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Activate or deactivate a user account")
    public ResponseEntity<UserSummaryDto> toggleUserActive(@PathVariable Long id) {
        return ResponseEntity.ok(dashboardService.toggleUserActive(id));
    }
}
