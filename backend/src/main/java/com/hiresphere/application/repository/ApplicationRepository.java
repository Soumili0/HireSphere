package com.hiresphere.application.repository;

import com.hiresphere.application.entity.Application;
import com.hiresphere.application.entity.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    /** Student's application tracker (FR-APP-03). */
    List<Application> findByStudentId(Long studentId);

    /** All applicants for a company's job (FR-CAM-01). */
    List<Application> findByJobId(Long jobId);

    /** All applicants for a company's job filtered by status (FR-CAM-02). */
    List<Application> findByJobIdAndStatus(Long jobId, ApplicationStatus status);

    /** Check whether a student already applied to this job (BR-02). */
    Optional<Application> findByStudentIdAndJobId(Long studentId, Long jobId);

    boolean existsByStudentIdAndJobId(Long studentId, Long jobId);

    /** All selected applications for a company — used to build placement_history (FR-COM-04). */
    List<Application> findByJobCompanyIdAndStatus(Long companyId, ApplicationStatus status);
}
