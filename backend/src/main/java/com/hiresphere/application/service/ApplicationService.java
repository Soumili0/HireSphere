package com.hiresphere.application.service;

import com.hiresphere.application.dto.ApplicationResponse;
import com.hiresphere.application.dto.UpdateStatusRequest;
import com.hiresphere.application.entity.*;
import com.hiresphere.application.repository.ApplicationRepository;
import com.hiresphere.application.repository.ApplicationStatusHistoryRepository;
import com.hiresphere.auth.repository.UserRepository;
import com.hiresphere.common.exception.BadRequestException;
import com.hiresphere.common.exception.ResourceNotFoundException;
import com.hiresphere.company.entity.CompanyProfile;
import com.hiresphere.company.repository.CompanyProfileRepository;
import com.hiresphere.job.entity.Job;
import com.hiresphere.job.entity.JobStatus;
import com.hiresphere.job.service.JobService;
import com.hiresphere.student.entity.StudentProfile;
import com.hiresphere.student.repository.StudentProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Application business logic (FR-APP-01 to FR-APP-08, Section 8.1).
 */
@Service
public class ApplicationService {

    // Allowed transitions per SRS Section 8.1 (BR-05)
    private static final Map<ApplicationStatus, Set<ApplicationStatus>> ALLOWED_TRANSITIONS;

    static {
        ALLOWED_TRANSITIONS = new EnumMap<>(ApplicationStatus.class);
        ALLOWED_TRANSITIONS.put(ApplicationStatus.APPLIED, EnumSet.of(
                ApplicationStatus.ASSESSMENT, ApplicationStatus.SHORTLISTED,
                ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.ASSESSMENT, EnumSet.of(
                ApplicationStatus.SHORTLISTED, ApplicationStatus.REJECTED,
                ApplicationStatus.WITHDRAWN));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.SHORTLISTED, EnumSet.of(
                ApplicationStatus.INTERVIEW, ApplicationStatus.REJECTED,
                ApplicationStatus.WITHDRAWN));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.INTERVIEW, EnumSet.of(
                ApplicationStatus.SELECTED, ApplicationStatus.REJECTED,
                ApplicationStatus.WITHDRAWN));
        // Final states — no transitions
        ALLOWED_TRANSITIONS.put(ApplicationStatus.SELECTED, EnumSet.noneOf(ApplicationStatus.class));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.REJECTED, EnumSet.noneOf(ApplicationStatus.class));
        ALLOWED_TRANSITIONS.put(ApplicationStatus.WITHDRAWN, EnumSet.noneOf(ApplicationStatus.class));
    }

    private final ApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final UserRepository userRepository;
    private final JobService jobService;

    public ApplicationService(ApplicationRepository applicationRepository,
                               ApplicationStatusHistoryRepository historyRepository,
                               StudentProfileRepository studentProfileRepository,
                               CompanyProfileRepository companyProfileRepository,
                               UserRepository userRepository,
                               JobService jobService) {
        this.applicationRepository = applicationRepository;
        this.historyRepository = historyRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.userRepository = userRepository;
        this.jobService = jobService;
    }

    // -------------------------------------------------------------------------
    // Student: apply
    // -------------------------------------------------------------------------

    /**
     * Student applies to an open job (FR-APP-01, FR-APP-02, BR-02, BR-03).
     */
    @Transactional
    public ApplicationResponse apply(String studentEmail, Long jobId) {
        StudentProfile student = getStudentProfile(studentEmail);
        Job job = jobService.getJobEntityById(jobId);

        // BR-03: job must be open and not past deadline
        if (job.getStatus() != JobStatus.OPEN) {
            throw new BadRequestException("This job is not accepting applications");
        }
        if (job.isPastDeadline()) {
            throw new BadRequestException("The application deadline has passed");
        }

        // BR-02: cannot apply if already applied (even if withdrawn)
        if (applicationRepository.existsByStudentIdAndJobId(student.getId(), jobId)) {
            throw new BadRequestException(
                    "You have already applied to this job. Withdrawn applications cannot be resubmitted.");
        }

        Application app = new Application();
        app.setStudent(student);
        app.setJob(job);
        app.setStatus(ApplicationStatus.APPLIED);
        Application saved = applicationRepository.save(app);

        // Record first history entry (FR-APP-05)
        recordHistory(saved, ApplicationStatus.APPLIED, studentEmail);

        return toResponse(saved);
    }

    // -------------------------------------------------------------------------
    // Student: withdraw
    // -------------------------------------------------------------------------

    /**
     * Student withdraws an application (FR-APP-06). Withdrawal is final (BR-02).
     */
    @Transactional
    public ApplicationResponse withdraw(String studentEmail, Long applicationId) {
        StudentProfile student = getStudentProfile(studentEmail);
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));

        if (!app.getStudent().getId().equals(student.getId())) {
            throw new BadRequestException("You do not own this application");
        }
        if (!app.getStatus().canWithdraw()) {
            throw new BadRequestException("Cannot withdraw — a final decision has already been recorded");
        }

        app.setStatus(ApplicationStatus.WITHDRAWN);
        applicationRepository.save(app);
        recordHistory(app, ApplicationStatus.WITHDRAWN, studentEmail);
        return toResponse(app);
    }

    // -------------------------------------------------------------------------
    // Student: tracker
    // -------------------------------------------------------------------------

    /** All applications for a student (FR-APP-03). */
    public List<ApplicationResponse> getStudentApplications(String studentEmail) {
        StudentProfile student = getStudentProfile(studentEmail);
        return applicationRepository.findByStudentId(student.getId())
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    // -------------------------------------------------------------------------
    // Company: list applicants and update status
    // -------------------------------------------------------------------------

    /** All applicants for a company's job (FR-CAM-01). */
    public List<ApplicationResponse> getApplicantsForJob(String companyEmail, Long jobId) {
        CompanyProfile company = getCompanyProfile(companyEmail);
        Job job = jobService.getJobEntityById(jobId);

        if (!job.getCompany().getId().equals(company.getId())) {
            throw new BadRequestException("You do not own this job"); // FR-CAM-05
        }
        return applicationRepository.findByJobId(jobId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    /**
     * Company changes an applicant's status (FR-CAM-03, BR-05).
     * SELECTED requires offeredRole + offeredPackage (FR-COM-05).
     */
    @Transactional
    public ApplicationResponse updateStatus(String companyEmail, Long applicationId,
                                             UpdateStatusRequest request) {
        CompanyProfile company = getCompanyProfile(companyEmail);
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));

        // FR-CAM-05: company may only change status of their own jobs
        if (!app.getJob().getCompany().getId().equals(company.getId())) {
            throw new BadRequestException("You do not own this application's job");
        }

        ApplicationStatus newStatus;
        try {
            newStatus = ApplicationStatus.valueOf(request.getStatus().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid status: " + request.getStatus());
        }

        // Validate lifecycle transition (BR-05)
        Set<ApplicationStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(
                app.getStatus(), Collections.emptySet());
        if (!allowed.contains(newStatus)) {
            throw new BadRequestException(
                    "Transition from " + app.getStatus() + " to " + newStatus + " is not allowed");
        }

        // FR-COM-05: SELECTED requires role + package
        if (newStatus == ApplicationStatus.SELECTED) {
            if (request.getOfferedRole() == null || request.getOfferedRole().isBlank()) {
                throw new BadRequestException("Offered role is required when selecting a candidate");
            }
            if (request.getOfferedPackage() == null) {
                throw new BadRequestException("Offered package (CTC in LPA) is required when selecting a candidate");
            }
            app.setOfferedRole(request.getOfferedRole());
            app.setOfferedPackage(request.getOfferedPackage());
        }

        app.setStatus(newStatus);
        applicationRepository.save(app);
        recordHistory(app, newStatus, companyEmail);
        return toResponse(app);
    }

    // -------------------------------------------------------------------------
    // Internal helpers
    // -------------------------------------------------------------------------

    private void recordHistory(Application app, ApplicationStatus status, String changedBy) {
        ApplicationStatusHistory h = new ApplicationStatusHistory();
        h.setApplication(app);
        h.setStatus(status);
        h.setChangedBy(changedBy);
        historyRepository.save(h);
    }

    private StudentProfile getStudentProfile(String email) {
        var user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return studentProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
    }

    private CompanyProfile getCompanyProfile(String email) {
        var user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return companyProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Company profile not found"));
    }

    public ApplicationResponse toResponse(Application app) {
        ApplicationResponse r = new ApplicationResponse();
        r.setApplicationId(app.getId());
        r.setStatus(app.getStatus().name());
        r.setAppliedAt(app.getAppliedAt());
        r.setUpdatedAt(app.getUpdatedAt());
        r.setOfferedRole(app.getOfferedRole());
        r.setOfferedPackage(app.getOfferedPackage());

        r.setJobId(app.getJob().getId());
        r.setJobTitle(app.getJob().getTitle());
        r.setCompanyId(app.getJob().getCompany().getId());
        r.setCompanyName(app.getJob().getCompany().getCompanyName());

        r.setStudentId(app.getStudent().getId());
        r.setStudentName(app.getStudent().getFullName());
        r.setStudentEmail(app.getStudent().getUser().getEmail());
        r.setCgpa(app.getStudent().getCgpa());
        r.setGraduationYear(app.getStudent().getGraduationYear());
        r.setDegree(app.getStudent().getDegree());
        r.setCollege(app.getStudent().getCollege());

        // Status history
        var history = historyRepository
                .findByApplicationIdOrderByChangedAtAsc(app.getId())
                .stream()
                .map(h -> new ApplicationResponse.StatusHistoryEntry(
                        h.getStatus().name(), h.getChangedBy(), h.getChangedAt()))
                .toList();
        r.setHistory(history);

        return r;
    }
}
