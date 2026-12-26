package com.hiresphere.admin.dto;

import java.time.LocalDateTime;

/**
 * Company details shown to an administrator in the verification queue (FR-ADM-02, FR-ADM-10).
 */
public class CompanyVerificationResponse {

    private Long companyId;
    private Long userId;
    private String companyName;
    private String industry;
    private String email;
    private String officialEmail;
    private String registrationNo;
    private String website;
    private String contactPerson;
    private String contactPhone;
    private String verificationStatus;
    private String rejectionReason;

    // Duplicate-detection flags (FR-ADM-11)
    private boolean duplicateRegistrationNo;
    private boolean freeMailDomain;

    private LocalDateTime createdAt;

    // --- getters / setters ---

    public Long getCompanyId() { return companyId; }
    public void setCompanyId(Long companyId) { this.companyId = companyId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getIndustry() { return industry; }
    public void setIndustry(String industry) { this.industry = industry; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getOfficialEmail() { return officialEmail; }
    public void setOfficialEmail(String officialEmail) { this.officialEmail = officialEmail; }

    public String getRegistrationNo() { return registrationNo; }
    public void setRegistrationNo(String registrationNo) { this.registrationNo = registrationNo; }

    public String getWebsite() { return website; }
    public void setWebsite(String website) { this.website = website; }

    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }

    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }

    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String verificationStatus) { this.verificationStatus = verificationStatus; }

    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }

    public boolean isDuplicateRegistrationNo() { return duplicateRegistrationNo; }
    public void setDuplicateRegistrationNo(boolean duplicateRegistrationNo) { this.duplicateRegistrationNo = duplicateRegistrationNo; }

    public boolean isFreeMailDomain() { return freeMailDomain; }
    public void setFreeMailDomain(boolean freeMailDomain) { this.freeMailDomain = freeMailDomain; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
