package com.hiresphere.job.service;

import com.hiresphere.auth.entity.Role;
import com.hiresphere.auth.repository.UserRepository;
import com.hiresphere.common.exception.BadRequestException;
import com.hiresphere.common.exception.ResourceNotFoundException;
import com.hiresphere.company.entity.CompanyProfile;
import com.hiresphere.company.entity.VerificationStatus;
import com.hiresphere.company.repository.CompanyProfileRepository;
import com.hiresphere.job.dto.CreateJobRequest;
import com.hiresphere.job.dto.JobResponse;
import com.hiresphere.job.entity.*;
import com.hiresphere.job.repository.JobRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Job management business logic (FR-JOB-01 to FR-JOB-13, Section 8.4).
 */
@Service
public class JobService {

    private final JobRepository jobRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final UserRepository userRepository;
    private final ScamScreeningService scamScreeningService;

    @Value("${app.company.first-jobs-review-count:3}")
    private int firstJobsReviewCount;

    public JobService(JobRepository jobRepository,
                      CompanyProfileRepository companyProfileRepository,
                      UserRepository userRepository,
                      ScamScreeningService scamScreeningService) {
        this.jobRepository = jobRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.userRepository = userRepository;
        this.scamScreeningService = scamScreeningService;
    }

    // -------------------------------------------------------------------------
    // Company: create job
    // -------------------------------------------------------------------------

    /**
     * Creates a job posting for a verified company (FR-JOB-01, FR-JOB-05, FR-JOB-09, FR-JOB-10).
     */
    @Transactional
    public JobResponse createJob(String companyEmail, CreateJobRequest request) {
        CompanyProfile company = getVerifiedCompany(companyEmail);

        if (request.getRequiredSkills() == null || request.getRequiredSkills().isEmpty()) {
            throw new BadRequestException("At least one required skill is mandatory");
        }

        Job job = new Job();
        job.setCompany(company);
        job.setTitle(request.getTitle());
        job.setDescription(request.getDescription());
        job.setSalaryMin(request.getSalaryMin());
        job.setSalaryMax(request.getSalaryMax());
        job.setMinCgpa(request.getMinCgpa());
        job.setMinGraduationYear(request.getMinGraduationYear());
        job.setRequiredDegree(request.getRequiredDegree());
        job.setLocation(request.getLocation());
        job.setDeadline(request.getDeadline());
        job.setBlockIneligible(request.isBlockIneligible());

        if (request.getWorkMode() != null) {
            try {
                job.setWorkMode(WorkMode.valueOf(request.getWorkMode().toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("Invalid work mode: " + request.getWorkMode());
            }
        }

        // Build skills
        List<JobSkill> skills = new ArrayList<>();
        for (String s : request.getRequiredSkills()) {
            JobSkill skill = new JobSkill();
            skill.setJob(job);
            skill.setSkillName(s.trim());
            skill.setRequired(true);
            skills.add(skill);
        }
        if (request.getPreferredSkills() != null) {
            for (String s : request.getPreferredSkills()) {
                JobSkill skill = new JobSkill();
                skill.setJob(job);
                skill.setSkillName(s.trim());
                skill.setRequired(false);
                skills.add(skill);
            }
        }
        job.setSkills(skills);

        // Determine initial status: Pending_Review or Open
        job.setStatus(determineInitialStatus(company, job));

        Job saved = jobRepository.save(job);
        return toResponse(saved);
    }

    /**
     * First 3 jobs rule (FR-JOB-09) + scam screening (FR-JOB-10).
     * Returns PENDING_REVIEW if either condition is met, otherwise OPEN.
     */
    private JobStatus determineInitialStatus(CompanyProfile company, Job job) {
        long publishedCount = jobRepository.countPublishedJobsByCompany(company.getId());
        if (publishedCount < firstJobsReviewCount) {
            return JobStatus.PENDING_REVIEW;
        }
        String combined = (job.getTitle() + " " + job.getDescription()).trim();
        if (scamScreeningService.containsScamIndicators(combined)) {
            return JobStatus.PENDING_REVIEW;
        }
        return JobStatus.OPEN;
    }

    // -------------------------------------------------------------------------
    // Company: edit and close
    // -------------------------------------------------------------------------

    @Transactional
    public JobResponse updateJob(String companyEmail, Long jobId, CreateJobRequest request) {
        CompanyProfile company = getVerifiedCompany(companyEmail);
        Job job = getOwnedJob(company, jobId);

        if (job.getStatus() == JobStatus.CLOSED || job.getStatus() == JobStatus.REMOVED) {
            throw new BadRequestException("Cannot edit a closed or removed job");
        }

        job.setTitle(request.getTitle());
        job.setDescription(request.getDescription());
        job.setSalaryMin(request.getSalaryMin());
        job.setSalaryMax(request.getSalaryMax());
        job.setMinCgpa(request.getMinCgpa());
        job.setMinGraduationYear(request.getMinGraduationYear());
        job.setRequiredDegree(request.getRequiredDegree());
        job.setLocation(request.getLocation());
        job.setDeadline(request.getDeadline());
        job.setBlockIneligible(request.isBlockIneligible());

        // Rebuild skills
        job.getSkills().clear();
        if (request.getRequiredSkills() != null) {
            for (String s : request.getRequiredSkills()) {
                JobSkill skill = new JobSkill();
                skill.setJob(job);
                skill.setSkillName(s.trim());
                skill.setRequired(true);
                job.getSkills().add(skill);
            }
        }
        if (request.getPreferredSkills() != null) {
            for (String s : request.getPreferredSkills()) {
                JobSkill skill = new JobSkill();
                skill.setJob(job);
                skill.setSkillName(s.trim());
                skill.setRequired(false);
                job.getSkills().add(skill);
            }
        }

        return toResponse(jobRepository.save(job));
    }

    @Transactional
    public JobResponse closeJob(String companyEmail, Long jobId) {
        CompanyProfile company = getVerifiedCompany(companyEmail);
        Job job = getOwnedJob(company, jobId);

        if (job.getStatus() != JobStatus.OPEN && job.getStatus() != JobStatus.PENDING_REVIEW) {
            throw new BadRequestException("Only OPEN or PENDING_REVIEW jobs can be closed");
        }

        job.setStatus(JobStatus.CLOSED);
        return toResponse(jobRepository.save(job));
    }

    // -------------------------------------------------------------------------
    // Student: browse
    // -------------------------------------------------------------------------

    /** All open jobs for students (FR-JOB-06). */
    public List<JobResponse> browseJobs(String location, String workMode, BigDecimal minSalary) {
        return jobRepository.findOpenJobsFiltered(location, workMode, minSalary)
                .stream()
                .filter(j -> !j.isPastDeadline())
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /** Get a single job by ID — students can only see OPEN jobs. */
    public JobResponse getJobForStudent(Long jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        if (job.getStatus() != JobStatus.OPEN || job.isPastDeadline()) {
            throw new ResourceNotFoundException("Job not found or no longer available");
        }
        return toResponse(job);
    }

    /** Company can see all their own jobs regardless of status. */
    public List<JobResponse> getCompanyJobs(String companyEmail) {
        CompanyProfile company = companyProfileRepository.findByUserId(
                userRepository.findByEmail(companyEmail)
                        .orElseThrow(() -> new ResourceNotFoundException("User not found")).getId())
                .orElseThrow(() -> new ResourceNotFoundException("Company profile not found"));
        return jobRepository.findByCompanyId(company.getId())
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    /** Admin: get all Pending_Review jobs. */
    public List<JobResponse> getPendingReviewJobs() {
        return jobRepository.findByStatus(JobStatus.PENDING_REVIEW)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    // -------------------------------------------------------------------------
    // Admin: moderate
    // -------------------------------------------------------------------------

    @Transactional
    public JobResponse approveJob(Long jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        if (job.getStatus() != JobStatus.PENDING_REVIEW) {
            throw new BadRequestException("Job is not in PENDING_REVIEW status");
        }
        job.setStatus(JobStatus.OPEN);
        return toResponse(jobRepository.save(job));
    }

    @Transactional
    public JobResponse removeJob(Long jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        job.setStatus(JobStatus.REMOVED);
        return toResponse(jobRepository.save(job));
    }

    @Transactional
    public JobResponse hideJob(Long jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        job.setStatus(JobStatus.HIDDEN);
        return toResponse(jobRepository.save(job));
    }

    @Transactional
    public JobResponse restoreJob(Long jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        if (job.getStatus() != JobStatus.HIDDEN) {
            throw new BadRequestException("Only HIDDEN jobs can be restored");
        }
        job.setStatus(JobStatus.OPEN);
        return toResponse(jobRepository.save(job));
    }

    // -------------------------------------------------------------------------
    // Internal helpers
    // -------------------------------------------------------------------------

    private CompanyProfile getVerifiedCompany(String email) {
        var user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        var company = companyProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Company profile not found"));
        if (company.getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new BadRequestException(
                    "Only verified companies can post jobs. Your status: "
                    + company.getVerificationStatus());
        }
        return company;
    }

    private Job getOwnedJob(CompanyProfile company, Long jobId) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        if (!job.getCompany().getId().equals(company.getId())) {
            throw new BadRequestException("You do not own this job");
        }
        return job;
    }

    public JobResponse toResponse(Job job) {
        JobResponse r = new JobResponse();
        r.setId(job.getId());
        r.setTitle(job.getTitle());
        r.setDescription(job.getDescription());
        r.setStatus(job.getStatus().name());
        r.setWorkMode(job.getWorkMode() != null ? job.getWorkMode().name() : null);
        r.setLocation(job.getLocation());
        r.setSalaryMin(job.getSalaryMin());
        r.setSalaryMax(job.getSalaryMax());
        r.setMinCgpa(job.getMinCgpa());
        r.setMinGraduationYear(job.getMinGraduationYear());
        r.setRequiredDegree(job.getRequiredDegree());
        r.setDeadline(job.getDeadline());
        r.setBlockIneligible(job.isBlockIneligible());
        r.setCreatedAt(job.getCreatedAt());

        r.setCompanyId(job.getCompany().getId());
        r.setCompanyName(job.getCompany().getCompanyName());
        r.setCompanyVerified(job.getCompany().getVerificationStatus() == VerificationStatus.VERIFIED);

        r.setRequiredSkills(job.getSkills().stream()
                .filter(JobSkill::isRequired).map(JobSkill::getSkillName).toList());
        r.setPreferredSkills(job.getSkills().stream()
                .filter(s -> !s.isRequired()).map(JobSkill::getSkillName).toList());
        return r;
    }

    /** Needed by ApplicationService to load a job. */
    public Job getJobEntityById(Long jobId) {
        return jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
    }
}
