package com.hiresphere.company.entity;

/**
 * Company verification status (SRS data dictionary, C-07).
 *
 * <p>Separate from users.status (Active / Inactive). A company's right to post
 * jobs comes from this field — only VERIFIED companies may publish jobs (BR-01).
 */
public enum VerificationStatus {
    PENDING,
    VERIFIED,
    REJECTED,
    SUSPENDED
}
