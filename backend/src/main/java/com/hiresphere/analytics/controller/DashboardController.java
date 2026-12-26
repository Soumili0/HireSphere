package com.hiresphere.analytics.controller;

import com.hiresphere.application.entity.ApplicationStatus;
import com.hiresphere.application.repository.ApplicationRepository;
import com.hiresphere.auth.entity.Role;
import com.hiresphere.auth.repository.UserRepository;
import com.hiresphere.common.dto.ApiResponse;
import com.hiresphere.common.exception.ResourceNotFoundException;
import com.hiresphere.company.entity.CompanyProfile;
import com.hiresphere.company.entity.VerificationStatus;
import com.hiresphere.company.repository.CompanyProfileRepository;
import com.hiresphere.cv.repository.JobMatchResultRepository;
import com.hiresphere.job.entity.JobStatus;
import com.hiresphere.job.repository.JobRepository;
import com.hiresphere.job.repository.JobReportRepository;
import com.hiresphere.job.entity.ReportStatus;
import com.hiresphere.student.repository.StudentProfileRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Dashboard summary endpoints (FR-DSH-01, FR-DSH-02, FR-DSH-03, FR-COM-04).
 */
@RestController
@RequestMapping("/api/dashboard")
@Tag(name = "Dashboard", description = "Role-specific dashboard summaries")
public class DashboardController {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;
    private final JobMatchResultRepository cvResultRepository;
    private final JobReportRepository jobReportRepository;

    public DashboardController(UserRepository userRepository,
                                StudentProfileRepository studentProfileRepository,
                                CompanyProfileRepository companyProfileRepository,
                                JobRepository jobRepository,
                                ApplicationRepository applicationRepository,
                                JobMatchResultRepository cvResultRepository,
                                JobReportRepository jobReportRepository) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.cvResultRepository = cvResultRepository;
        this.jobReportRepository = jobReportRepository;
    }

    /** Student dashboard summary (FR-DSH-01). */
    @GetMapping("/student")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Student dashboard summary", description = "FR-DSH-01")
    public ResponseEntity<ApiResponse<Map<String, Object>>> studentDashboard(Authentication auth) {
        var user = userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        var student = studentProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));

        var apps = applicationRepository.findByStudentId(student.getId());
        Map<String, Long> statusCounts = apps.stream()
                .collect(Collectors.groupingBy(a -> a.getStatus().name(), Collectors.counting()));

        var cvHistory = cvResultRepository.findByResumeStudentIdOrderByCreatedAtDesc(student.getId());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("totalApplications", apps.size());
        data.put("applicationsByStatus", statusCounts);
        data.put("openJobs", jobRepository.findByStatus(JobStatus.OPEN).size());
        data.put("cvAnalysesRun", cvHistory.size());
        data.put("lastCvMatchPercent", cvHistory.isEmpty() ? null : cvHistory.get(0).getMatchPercent());
        return ResponseEntity.ok(ApiResponse.ok(data));
    }

    /** Company dashboard summary (FR-DSH-02). */
    @GetMapping("/company")
    @PreAuthorize("hasRole('COMPANY')")
    @Operation(summary = "Company dashboard summary", description = "FR-DSH-02")
    public ResponseEntity<ApiResponse<Map<String, Object>>> companyDashboard(Authentication auth) {
        var user = userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        var company = companyProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Company profile not found"));

        var jobs = jobRepository.findByCompanyId(company.getId());
        long openJobs = jobs.stream().filter(j -> j.getStatus() == JobStatus.OPEN).count();
        long pendingJobs = jobs.stream().filter(j -> j.getStatus() == JobStatus.PENDING_REVIEW).count();

        long totalApplicants = jobs.stream()
                .mapToLong(j -> applicationRepository.findByJobId(j.getId()).size()).sum();

        // Hiring history (FR-COM-04) — count SELECTED applications
        var selected = applicationRepository.findByJobCompanyIdAndStatus(
                company.getId(), ApplicationStatus.SELECTED);
        long totalHires = selected.size();
        double avgPackage = selected.stream()
                .filter(a -> a.getOfferedPackage() != null)
                .mapToDouble(a -> a.getOfferedPackage().doubleValue())
                .average().orElse(0.0);
        double maxPackage = selected.stream()
                .filter(a -> a.getOfferedPackage() != null)
                .mapToDouble(a -> a.getOfferedPackage().doubleValue())
                .max().orElse(0.0);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("verificationStatus", company.getVerificationStatus().name());
        data.put("totalJobs", jobs.size());
        data.put("openJobs", openJobs);
        data.put("pendingReviewJobs", pendingJobs);
        data.put("totalApplicants", totalApplicants);
        data.put("totalHires", totalHires);
        data.put("showHiringStats", totalHires >= 3); // BR-14: hide if < 3 hires
        if (totalHires >= 3) {
            data.put("avgPackageLpa", Math.round(avgPackage * 10.0) / 10.0);
            data.put("maxPackageLpa", Math.round(maxPackage * 10.0) / 10.0);
        }
        return ResponseEntity.ok(ApiResponse.ok(data));
    }

    /** Admin dashboard summary (FR-DSH-03). */
    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Admin dashboard summary", description = "FR-DSH-03")
    public ResponseEntity<ApiResponse<Map<String, Object>>> adminDashboard() {
        long totalStudents = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.STUDENT).count();
        long totalCompanies = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.COMPANY).count();
        long pendingVerifications = companyProfileRepository.findAll().stream()
                .filter(c -> c.getVerificationStatus() == VerificationStatus.PENDING).count();
        long activeJobs = jobRepository.findByStatus(JobStatus.OPEN).size();
        long pendingJobs = jobRepository.findByStatus(JobStatus.PENDING_REVIEW).size();
        long openReports = jobReportRepository.findByStatus(ReportStatus.OPEN).size();
        long totalApplications = applicationRepository.count();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("totalStudents", totalStudents);
        data.put("totalCompanies", totalCompanies);
        data.put("pendingVerifications", pendingVerifications);
        data.put("activeJobs", activeJobs);
        data.put("pendingReviewJobs", pendingJobs);
        data.put("openReports", openReports);
        data.put("totalApplications", totalApplications);
        return ResponseEntity.ok(ApiResponse.ok(data));
    }
}
