package com.hiresphere.auth.entity;

/**
 * Account-level status (FR-AUTH-08). A deactivated user cannot log in.
 *
 * <p>Note: this is separate from a company's verification_status. A company's
 * right to post jobs comes from CompanyProfile.verificationStatus, not from
 * this field (SRS data dictionary, C-07).
 */
public enum AccountStatus {
    ACTIVE,
    INACTIVE
}
