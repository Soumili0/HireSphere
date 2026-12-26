package com.hiresphere.admin.service;

import com.hiresphere.admin.dto.CompanyVerificationResponse;
import com.hiresphere.admin.entity.AuditLog;
import com.hiresphere.admin.repository.AuditLogRepository;
import com.hiresphere.auth.entity.AccountStatus;
import com.hiresphere.auth.entity.User;
import com.hiresphere.auth.repository.UserRepository;
import com.hiresphere.common.exception.BadRequestException;
import com.hiresphere.common.exception.ResourceNotFoundException;
import com.hiresphere.company.entity.CompanyProfile;
import com.hiresphere.company.entity.VerificationStatus;
import com.hiresphere.company.repository.CompanyProfileRepository;
import com.hiresphere.job.entity.JobStatus;
import com.hiresphere.job.repository.JobRepository;
import com.hiresphere.notification.service.NotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Administration service: company verification, user management, audit log (FR-ADM-01 to FR-ADM-15).
 */
@Service
public class AdminService {

    /** Free-mail domains that trigger extra review (FR-ADM-09). */
    private static final List<String> FREE_MAIL_DOMAINS = Arrays.asList(
            "gmail.com", "yahoo.com", "hotmail.com", "outlook.com",
            "rediffmail.com", "ymail.com", "protonmail.com", "icloud.com"
    );

    private final CompanyProfileRepository companyProfileRepository;
    private final UserRepository userRepository;
    private final JobRepository jobRepository;
    private final AuditLogRepository auditLogRepository;
    private final NotificationService notificationService;

    public AdminService(CompanyProfileRepository companyProfileRepository,
                        UserRepository userRepository,
                        JobRepository jobRepository,
                        AuditLogRepository auditLogRepository,
                        NotificationService notificationService) {
        this.companyProfileRepository = companyProfileRepository;
        this.userRepository = userRepository;
        this.jobRepository = jobRepository;
        this.auditLogRepository = auditLogRepository;
        this.notificationService = notificationService;
    }

    // -------------------------------------------------------------------------
    // Company verification queue
    // -------------------------------------------------------------------------

    /** All pending companies with duplicate-detection flags (FR-ADM-02, FR-ADM-11). */
    public List<CompanyVerificationResponse> getPendingCompanies() {
        return companyProfileRepository.findAll().stream()
                .filter(c -> c.getVerificationStatus() == VerificationStatus.PENDING)
                .map(this::toVerificationResponse)
                .collect(Collectors.toList());
    }

    /** All companies (all statuses) for the admin dashboard. */
    public List<CompanyVerificationResponse> getAllCompanies() {
        return companyProfileRepository.findAll().stream()
                .map(this::toVerificationResponse)
                .collect(Collectors.toList());
    }

    /**
     * Approve a pending company (FR-ADM-02, FR-ADM-10, FR-ADM-13).
     * Logs the decision to the audit log and notifies the company.
     */
    @Transactional
    public CompanyVerificationResponse approveCompany(Long companyId, String adminEmail, String reason) {
        CompanyProfile company = getCompany(companyId);
        if (company.getVerificationStatus() != VerificationStatus.PENDING) {
            throw new BadRequestException("Company is not in PENDING status");
        }

        company.setVerificationStatus(VerificationStatus.VERIFIED);
        company.setRejectionReason(null);
        companyProfileRepository.save(company);

        writeAuditLog(adminEmail, "COMPANY_APPROVED", "COMPANY", companyId, reason);
        notificationService.notifyCompanyVerified(company.getUser().getId());

        return toVerificationResponse(company);
    }

    /**
     * Reject a pending company (FR-ADM-02, FR-ADM-13).
     */
    @Transactional
    public CompanyVerificationResponse rejectCompany(Long companyId, String adminEmail, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new BadRequestException("Rejection reason is required");
        }
        CompanyProfile company = getCompany(companyId);

        company.setVerificationStatus(VerificationStatus.REJECTED);
        company.setRejectionReason(reason);
        companyProfileRepository.save(company);

        writeAuditLog(adminEmail, "COMPANY_REJECTED", "COMPANY", companyId, reason);
        notificationService.notifyCompanyRejected(company.getUser().getId(), reason);

        return toVerificationResponse(company);
    }

    /**
     * Suspend a verified company (FR-ADM-12, FR-ADM-13).
     * All the company's OPEN jobs are hidden automatically.
     * Applicants for those jobs are notified.
     */
    @Transactional
    public CompanyVerificationResponse suspendCompany(Long companyId, String adminEmail, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new BadRequestException("Suspension reason is required");
        }
        CompanyProfile company = getCompany(companyId);

        company.setVerificationStatus(VerificationStatus.SUSPENDED);
        company.setRejectionReason(reason);
        companyProfileRepository.save(company);

        // Hide all OPEN jobs (FR-ADM-12)
        jobRepository.findByCompanyId(companyId).stream()
                .filter(j -> j.getStatus() == JobStatus.OPEN)
                .forEach(j -> {
                    j.setStatus(JobStatus.HIDDEN);
                    jobRepository.save(j);
                });

        writeAuditLog(adminEmail, "COMPANY_SUSPENDED", "COMPANY", companyId, reason);
        notificationService.notifyCompanySuspended(company.getUser().getId());

        return toVerificationResponse(company);
    }

    // -------------------------------------------------------------------------
    // User management (FR-ADM-01)
    // -------------------------------------------------------------------------

    @Transactional
    public void deactivateUser(Long userId, String adminEmail) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setStatus(AccountStatus.INACTIVE);
        userRepository.save(user);
        writeAuditLog(adminEmail, "USER_DEACTIVATED", "USER", userId, null);
    }

    @Transactional
    public void activateUser(Long userId, String adminEmail) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setStatus(AccountStatus.ACTIVE);
        userRepository.save(user);
        writeAuditLog(adminEmail, "USER_ACTIVATED", "USER", userId, null);
    }

    // -------------------------------------------------------------------------
    // Audit log (FR-ADM-07)
    // -------------------------------------------------------------------------

    public List<AuditLog> getAuditLog() {
        return auditLogRepository.findAllByOrderByCreatedAtDesc();
    }

    // -------------------------------------------------------------------------
    // Internal helpers
    // -------------------------------------------------------------------------

    private CompanyProfile getCompany(Long companyId) {
        return companyProfileRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));
    }

    /** Writes one audit log entry (FR-ADM-13). */
    private void writeAuditLog(String adminEmail, String action, String targetType,
                                Long targetId, String reason) {
        User admin = userRepository.findByEmail(adminEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found"));
        AuditLog log = new AuditLog();
        log.setAdmin(admin);
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setReason(reason);
        auditLogRepository.save(log);
    }

    /** Maps a CompanyProfile to the verification response DTO with duplicate flags. */
    private CompanyVerificationResponse toVerificationResponse(CompanyProfile company) {
        CompanyVerificationResponse r = new CompanyVerificationResponse();
        r.setCompanyId(company.getId());
        r.setUserId(company.getUser().getId());
        r.setCompanyName(company.getCompanyName());
        r.setIndustry(company.getIndustry());
        r.setEmail(company.getUser().getEmail());
        r.setOfficialEmail(company.getOfficialEmail());
        r.setRegistrationNo(company.getRegistrationNo());
        r.setWebsite(company.getWebsite());
        r.setContactPerson(company.getContactPerson());
        r.setContactPhone(company.getContactPhone());
        r.setVerificationStatus(company.getVerificationStatus().name());
        r.setRejectionReason(company.getRejectionReason());
        r.setCreatedAt(company.getCreatedAt());

        // Duplicate registration number detection (FR-ADM-11)
        if (company.getRegistrationNo() != null) {
            long count = companyProfileRepository.findAll().stream()
                    .filter(c -> !c.getId().equals(company.getId()))
                    .filter(c -> company.getRegistrationNo().equalsIgnoreCase(c.getRegistrationNo()))
                    .count();
            r.setDuplicateRegistrationNo(count > 0);
        }

        // Free-mail domain flag (FR-ADM-09)
        if (company.getOfficialEmail() != null && company.getOfficialEmail().contains("@")) {
            String domain = company.getOfficialEmail().split("@")[1].toLowerCase();
            r.setFreeMailDomain(FREE_MAIL_DOMAINS.contains(domain));
        }

        return r;
    }
}
