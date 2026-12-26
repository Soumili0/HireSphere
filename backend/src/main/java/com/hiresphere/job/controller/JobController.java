package com.hiresphere.job.controller;

import com.hiresphere.common.dto.ApiResponse;
import com.hiresphere.job.dto.CreateJobRequest;
import com.hiresphere.job.dto.JobResponse;
import com.hiresphere.job.service.JobService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * Job management endpoints (Phase 2).
 *
 * <p>Company endpoints (require ROLE_COMPANY):
 * <ul>
 *   <li>POST   /api/jobs            — create job</li>
 *   <li>PUT    /api/jobs/{id}       — edit job</li>
 *   <li>POST   /api/jobs/{id}/close — close job</li>
 *   <li>GET    /api/jobs/my         — list company's own jobs</li>
 * </ul>
 *
 * <p>Student/public endpoints (require ROLE_STUDENT or authenticated):
 * <ul>
 *   <li>GET    /api/jobs            — browse open jobs (with optional filters)</li>
 *   <li>GET    /api/jobs/{id}       — job details</li>
 * </ul>
 *
 * <p>Admin endpoints (require ROLE_ADMIN):
 * <ul>
 *   <li>GET    /api/jobs/admin/pending      — list Pending_Review jobs</li>
 *   <li>POST   /api/jobs/admin/{id}/approve — approve a Pending_Review job</li>
 *   <li>POST   /api/jobs/admin/{id}/remove  — remove a job</li>
 *   <li>POST   /api/jobs/admin/{id}/hide    — hide a job</li>
 *   <li>POST   /api/jobs/admin/{id}/restore — restore a hidden job</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/jobs")
@Tag(name = "Jobs", description = "Job posting, browsing, and moderation")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    // --- Company ---

    @PostMapping
    @PreAuthorize("hasRole('COMPANY')")
    @Operation(summary = "Create a job posting", description = "FR-JOB-01, FR-JOB-05, FR-JOB-09, FR-JOB-10")
    public ResponseEntity<ApiResponse<JobResponse>> createJob(
            @Valid @RequestBody CreateJobRequest request,
            Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.createJob(auth.getName(), request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('COMPANY')")
    @Operation(summary = "Edit a job posting", description = "FR-JOB-03")
    public ResponseEntity<ApiResponse<JobResponse>> updateJob(
            @PathVariable Long id,
            @Valid @RequestBody CreateJobRequest request,
            Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.updateJob(auth.getName(), id, request)));
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasRole('COMPANY')")
    @Operation(summary = "Close a job posting", description = "FR-JOB-03")
    public ResponseEntity<ApiResponse<JobResponse>> closeJob(
            @PathVariable Long id,
            Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.closeJob(auth.getName(), id)));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('COMPANY')")
    @Operation(summary = "Get company's own job listings")
    public ResponseEntity<ApiResponse<List<JobResponse>>> getMyJobs(Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getCompanyJobs(auth.getName())));
    }

    // --- Student / public ---

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Browse open jobs", description = "FR-JOB-06")
    public ResponseEntity<ApiResponse<List<JobResponse>>> browseJobs(
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String workMode,
            @RequestParam(required = false) BigDecimal minSalary) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.browseJobs(location, workMode, minSalary)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get job details", description = "FR-JOB-07")
    public ResponseEntity<ApiResponse<JobResponse>> getJob(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getJobForStudent(id)));
    }

    // --- Admin ---

    @GetMapping("/admin/pending")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get all Pending_Review jobs", description = "FR-ADM-03")
    public ResponseEntity<ApiResponse<List<JobResponse>>> getPendingJobs() {
        return ResponseEntity.ok(ApiResponse.ok(jobService.getPendingReviewJobs()));
    }

    @PostMapping("/admin/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Approve a Pending_Review job")
    public ResponseEntity<ApiResponse<JobResponse>> approveJob(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.approveJob(id)));
    }

    @PostMapping("/admin/{id}/remove")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Remove a job", description = "FR-JOB-08")
    public ResponseEntity<ApiResponse<JobResponse>> removeJob(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.removeJob(id)));
    }

    @PostMapping("/admin/{id}/hide")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Hide a job", description = "FR-JOB-08")
    public ResponseEntity<ApiResponse<JobResponse>> hideJob(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.hideJob(id)));
    }

    @PostMapping("/admin/{id}/restore")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Restore a hidden job")
    public ResponseEntity<ApiResponse<JobResponse>> restoreJob(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(jobService.restoreJob(id)));
    }
}
