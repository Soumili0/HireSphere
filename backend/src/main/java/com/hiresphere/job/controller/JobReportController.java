package com.hiresphere.job.controller;

import com.hiresphere.common.dto.ApiResponse;
import com.hiresphere.job.dto.JobReportResponse;
import com.hiresphere.job.dto.ReportJobRequest;
import com.hiresphere.job.service.JobReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Job report endpoints (FR-JOB-11, FR-ADM-15).
 *
 * <p>Student: POST /api/jobs/{id}/report
 * <p>Admin:   GET/POST /api/jobs/admin/reports
 */
@RestController
@Tag(name = "Job Reports", description = "Student job reports and admin report queue")
public class JobReportController {

    private final JobReportService reportService;

    public JobReportController(JobReportService reportService) {
        this.reportService = reportService;
    }

    // --- Student ---

    @PostMapping("/api/jobs/{jobId}/report")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Report a suspicious job", description = "FR-JOB-11, FR-JOB-13")
    public ResponseEntity<ApiResponse<JobReportResponse>> reportJob(
            @PathVariable Long jobId,
            @Valid @RequestBody ReportJobRequest request,
            Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Report submitted. Thank you for helping keep HireSphere safe.",
                reportService.reportJob(auth.getName(), jobId, request)));
    }

    // --- Admin ---

    @GetMapping("/api/admin/reports")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get the open reports queue", description = "FR-ADM-15")
    public ResponseEntity<ApiResponse<List<JobReportResponse>>> getOpenReports() {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getOpenReports()));
    }

    @GetMapping("/api/admin/reports/jobs/{jobId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get report history for a job", description = "FR-ADM-15")
    public ResponseEntity<ApiResponse<List<JobReportResponse>>> getReportsForJob(
            @PathVariable Long jobId) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getReportsForJob(jobId)));
    }

    @PostMapping("/api/admin/reports/{reportId}/uphold")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Uphold a report — job set to REMOVED", description = "FR-ADM-15")
    public ResponseEntity<ApiResponse<JobReportResponse>> upholdReport(
            @PathVariable Long reportId) {
        return ResponseEntity.ok(ApiResponse.ok("Report upheld, job removed",
                reportService.upholdReport(reportId)));
    }

    @PostMapping("/api/admin/reports/{reportId}/dismiss")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Dismiss a report — job restored to OPEN", description = "FR-ADM-15")
    public ResponseEntity<ApiResponse<JobReportResponse>> dismissReport(
            @PathVariable Long reportId) {
        return ResponseEntity.ok(ApiResponse.ok("Report dismissed, job restored",
                reportService.dismissReport(reportId)));
    }
}
