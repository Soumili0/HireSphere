package com.hiresphere.job.repository;

import com.hiresphere.job.entity.Job;
import com.hiresphere.job.entity.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface JobRepository extends JpaRepository<Job, Long> {

    /** All jobs for a company (recruiter view). */
    List<Job> findByCompanyId(Long companyId);

    /** Browse open jobs — student view (FR-JOB-06). */
    List<Job> findByStatus(JobStatus status);

    /** Browse with optional filters. */
    @Query("SELECT j FROM Job j WHERE j.status = 'OPEN' " +
           "AND (:location IS NULL OR LOWER(j.location) LIKE LOWER(CONCAT('%', :location, '%'))) " +
           "AND (:workMode IS NULL OR j.workMode = :workMode) " +
           "AND (:minSalary IS NULL OR j.salaryMin >= :minSalary)")
    List<Job> findOpenJobsFiltered(@Param("location") String location,
                                   @Param("workMode") String workMode,
                                   @Param("minSalary") java.math.BigDecimal minSalary);

    /** Count how many OPEN/PENDING_REVIEW/CLOSED jobs a company has ever published (for first-3 rule). */
    @Query("SELECT COUNT(j) FROM Job j WHERE j.company.id = :companyId " +
           "AND j.status IN ('OPEN','PENDING_REVIEW','CLOSED','HIDDEN','REMOVED')")
    long countPublishedJobsByCompany(@Param("companyId") Long companyId);
}
