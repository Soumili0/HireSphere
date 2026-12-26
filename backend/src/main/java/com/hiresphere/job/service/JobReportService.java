package com.hiresphere.job.service;

import com.hiresphere.auth.repository.UserRepository;
import com.hiresphere.common.exception.BadRequestException;
import com.hiresphere.common.exception.ResourceNotFoundException;
import com.hiresphere.job.dto.JobReportResponse;
import com.hiresphere.job.dto.ReportJobRequest;
import com.hiresphere.job.entity.*;
import com.hiresphere.job.repository.JobReportRepository;
import com.hiresphere.job.repository.JobRepository;
import com.hiresphere.student.entity.StudentProfile;
import com.hiresphere.student.repository.StudentProfileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Student job reporting and admin report-queue management (FR-JOB-11, FR-ADM-15).
 *
 * <p>When the number of OPEN reports from different students reaches the configurable
 * threshold (default 3), the job is automatically hidden and added to the admin
 * reports queue (FR-JOB-11).
 */
@Service
public class JobReportService {

    @Value("${app.company.report-hide-threshold:3}")
    private int reportHideThreshold;

    private final JobReportRepository reportRepository;
    private final JobRepository jobRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final UserRepository userRepository;

    public JobReportService(JobReportRepository reportRepository,
                             JobRepository jobRepository,
                             StudentProfileRepository studentProfileRepository,
                             UserRepository userRepository) {
        this.reportRepository = reportRepository;
        this.jobRepository = jobRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.userRepository = userRepository;
    }

    // -------------------------------------------------------------------------
    // Student: submit a report
    // -------------------------------------------------------------------------

    /**
     * Student reports a job (FR-JOB-11).
     * Duplicate reports by the same student are silently ignored (UC-12 step 3a).
     * When threshold is reached the job is auto-hidden.
     */
    @Transactional
    public JobReportResponse reportJob(String studentEmail, Long jobId, ReportJobRequest request) {
        StudentProfile student = getStudentProfile(studentEmail);
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));

        // One report per student per job
        if (reportRepository.findByJobIdAndStudentId(jobId, student.getId()).isPresent()) {
            throw new BadRequestException("You have already reported this job");
        }

        JobReport report = new JobReport();
        report.setJob(job);
        report.setStudent(student);
        report.setReason(request.getReason());
        report.setComment(request.getComment());
        report.setStatus(ReportStatus.OPEN);
        reportRepository.save(report);

        // Auto-hide when threshold reached (FR-JOB-11)
        long openReports = reportRepository.countByJobIdAndStatus(jobId, ReportStatus.OPEN);
        if (openReports >= reportHideThreshold && job.getStatus() == JobStatus.OPEN) {
            job.setStatus(JobStatus.HIDDEN);
            jobRepository.save(job);
        }

        return toResponse(report);
    }

    // -------------------------------------------------------------------------
    // Admin: view and decide
    // -------------------------------------------------------------------------

    /** All open reports in the admin queue (FR-ADM-15). */
    public List<JobReportResponse> getOpenReports() {
        return reportRepository.findByStatus(ReportStatus.OPEN)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    /** Report history for a specific job (FR-ADM-15). */
    public List<JobReportResponse> getReportsForJob(Long jobId) {
        return reportRepository.findByJobId(jobId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    /**
     * Admin upholds a report — job set to REMOVED (FR-ADM-15).
     */
    @Transactional
    public JobReportResponse upholdReport(Long reportId) {
        JobReport report = getReport(reportId);
        report.setStatus(ReportStatus.UPHELD);
        reportRepository.save(report);

        Job job = report.getJob();
        job.setStatus(JobStatus.REMOVED);
        jobRepository.save(job);

        return toResponse(report);
    }

    /**
     * Admin dismisses a report — job restored to OPEN (FR-ADM-15).
     */
    @Transactional
    public JobReportResponse dismissReport(Long reportId) {
        JobReport report = getReport(reportId);
        report.setStatus(ReportStatus.DISMISSED);
        reportRepository.save(report);

        Job job = report.getJob();
        if (job.getStatus() == JobStatus.HIDDEN) {
            job.setStatus(JobStatus.OPEN);
            jobRepository.save(job);
        }

        return toResponse(report);
    }

    // -------------------------------------------------------------------------
    // Internal
    // -------------------------------------------------------------------------

    private JobReport getReport(Long reportId) {
        return reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found"));
    }

    private StudentProfile getStudentProfile(String email) {
        var user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return studentProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
    }

    public JobReportResponse toResponse(JobReport r) {
        JobReportResponse dto = new JobReportResponse();
        dto.setReportId(r.getId());
        dto.setJobId(r.getJob().getId());
        dto.setJobTitle(r.getJob().getTitle());
        dto.setStudentId(r.getStudent().getId());
        dto.setStudentName(r.getStudent().getFullName());
        dto.setReason(r.getReason());
        dto.setComment(r.getComment());
        dto.setStatus(r.getStatus().name());
        dto.setCreatedAt(r.getCreatedAt());
        return dto;
    }
}
