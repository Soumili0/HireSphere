package com.hiresphere.job.repository;

import com.hiresphere.job.entity.JobReport;
import com.hiresphere.job.entity.ReportStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JobReportRepository extends JpaRepository<JobReport, Long> {

    /** All reports for a specific job (admin report history view). */
    List<JobReport> findByJobId(Long jobId);

    /** All open reports — admin queue (FR-ADM-15). */
    List<JobReport> findByStatus(ReportStatus status);

    /** Count open reports for a job — used for auto-hide threshold (FR-JOB-11). */
    long countByJobIdAndStatus(Long jobId, ReportStatus status);

    /** Check if a student already reported this job (one report per student per job). */
    Optional<JobReport> findByJobIdAndStudentId(Long jobId, Long studentId);
}
