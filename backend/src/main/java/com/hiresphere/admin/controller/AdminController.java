package com.hiresphere.admin.controller;

import com.hiresphere.admin.dto.CompanyVerificationResponse;
import com.hiresphere.admin.dto.VerificationDecisionRequest;
import com.hiresphere.admin.entity.AuditLog;
import com.hiresphere.admin.service.AdminService;
import com.hiresphere.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Admin-only endpoints (FR-ADM-01 to FR-ADM-15).
 * All routes require ROLE_ADMIN.
 *
 * <ul>
 *   <li>GET  /api/admin/companies/pending     — verification queue</li>
 *   <li>GET  /api/admin/companies             — all companies</li>
 *   <li>POST /api/admin/companies/{id}/approve</li>
 *   <li>POST /api/admin/companies/{id}/reject</li>
 *   <li>POST /api/admin/companies/{id}/suspend</li>
 *   <li>POST /api/admin/users/{id}/activate</li>
 *   <li>POST /api/admin/users/{id}/deactivate</li>
 *   <li>GET  /api/admin/audit-log             — audit log</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Administration", description = "Admin-only platform management")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    // --- Company verification ---

    @GetMapping("/companies/pending")
    @Operation(summary = "Get pending company registrations", description = "FR-ADM-02, FR-ADM-11")
    public ResponseEntity<ApiResponse<List<CompanyVerificationResponse>>> getPendingCompanies() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getPendingCompanies()));
    }

    @GetMapping("/companies")
    @Operation(summary = "Get all companies (all statuses)", description = "FR-ADM-01")
    public ResponseEntity<ApiResponse<List<CompanyVerificationResponse>>> getAllCompanies() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getAllCompanies()));
    }

    @PostMapping("/companies/{id}/approve")
    @Operation(summary = "Approve a company registration",
            description = "FR-ADM-02, FR-ADM-10, FR-ADM-13")
    public ResponseEntity<ApiResponse<CompanyVerificationResponse>> approveCompany(
            @PathVariable Long id,
            @RequestBody(required = false) VerificationDecisionRequest request,
            Authentication auth) {
        String reason = request != null ? request.getReason() : null;
        return ResponseEntity.ok(ApiResponse.ok("Company approved",
                adminService.approveCompany(id, auth.getName(), reason)));
    }

    @PostMapping("/companies/{id}/reject")
    @Operation(summary = "Reject a company registration", description = "FR-ADM-02, FR-ADM-13")
    public ResponseEntity<ApiResponse<CompanyVerificationResponse>> rejectCompany(
            @PathVariable Long id,
            @RequestBody VerificationDecisionRequest request,
            Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok("Company rejected",
                adminService.rejectCompany(id, auth.getName(), request.getReason())));
    }

    @PostMapping("/companies/{id}/suspend")
    @Operation(summary = "Suspend a company and hide all its jobs", description = "FR-ADM-12, FR-ADM-13")
    public ResponseEntity<ApiResponse<CompanyVerificationResponse>> suspendCompany(
            @PathVariable Long id,
            @RequestBody VerificationDecisionRequest request,
            Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok("Company suspended",
                adminService.suspendCompany(id, auth.getName(), request.getReason())));
    }

    // --- User management ---

    @PostMapping("/users/{id}/activate")
    @Operation(summary = "Activate a user account", description = "FR-ADM-01")
    public ResponseEntity<ApiResponse<Void>> activateUser(
            @PathVariable Long id, Authentication auth) {
        adminService.activateUser(id, auth.getName());
        return ResponseEntity.ok(ApiResponse.ok("User activated", null));
    }

    @PostMapping("/users/{id}/deactivate")
    @Operation(summary = "Deactivate a user account", description = "FR-ADM-01, FR-AUTH-08")
    public ResponseEntity<ApiResponse<Void>> deactivateUser(
            @PathVariable Long id, Authentication auth) {
        adminService.deactivateUser(id, auth.getName());
        return ResponseEntity.ok(ApiResponse.ok("User deactivated", null));
    }

    // --- Audit log ---

    @GetMapping("/audit-log")
    @Operation(summary = "Get the audit log", description = "FR-ADM-07")
    public ResponseEntity<ApiResponse<List<AuditLog>>> getAuditLog() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getAuditLog()));
    }
}
