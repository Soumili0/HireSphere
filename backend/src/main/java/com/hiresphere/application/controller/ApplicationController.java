package com.hiresphere.application.controller;

import com.hiresphere.application.dto.ApplicationResponse;
import com.hiresphere.application.dto.UpdateStatusRequest;
import com.hiresphere.application.service.ApplicationService;
import com.hiresphere.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Application endpoints (Phase 2).
 *
 * <p>Student endpoints:
 * <ul>
 *   <li>POST  /api/applications/jobs/{jobId}  — apply</li>
 *   <li>POST  /api/applications/{id}/withdraw — withdraw</li>
 *   <li>GET   /api/applications/my            — application tracker</li>
 * </ul>
 *
 * <p>Company endpoints:
 * <ul>
 *   <li>GET   /api/applications/jobs/{jobId}            — list applicants</li>
 *   <li>PATCH /api/applications/{id}/status             — update status</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/applications")
@Tag(name = "Applications", description = "Apply, track, and manage recruitment")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    // --- Student ---

    @PostMapping("/jobs/{jobId}")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Apply for a job", description = "FR-APP-01, BR-02, BR-03")
    public ResponseEntity<ApiResponse<ApplicationResponse>> apply(
            @PathVariable Long jobId,
            Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok("Application submitted",
                applicationService.apply(auth.getName(), jobId)));
    }

    @PostMapping("/{id}/withdraw")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Withdraw an application", description = "FR-APP-06")
    public ResponseEntity<ApiResponse<ApplicationResponse>> withdraw(
            @PathVariable Long id,
            Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok("Application withdrawn",
                applicationService.withdraw(auth.getName(), id)));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get the student's application tracker", description = "FR-APP-03")
    public ResponseEntity<ApiResponse<List<ApplicationResponse>>> getMyApplications(
            Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(
                applicationService.getStudentApplications(auth.getName())));
    }

    // --- Company ---

    @GetMapping("/jobs/{jobId}")
    @PreAuthorize("hasRole('COMPANY')")
    @Operation(summary = "List applicants for a job", description = "FR-CAM-01, FR-CAM-05")
    public ResponseEntity<ApiResponse<List<ApplicationResponse>>> getApplicants(
            @PathVariable Long jobId,
            Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(
                applicationService.getApplicantsForJob(auth.getName(), jobId)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('COMPANY')")
    @Operation(summary = "Update applicant status", description = "FR-CAM-03, FR-COM-05, BR-05")
    public ResponseEntity<ApiResponse<ApplicationResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequest request,
            Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(
                applicationService.updateStatus(auth.getName(), id, request)));
    }
}
