package com.hiresphere.application.entity;

/**
 * Application status lifecycle (SRS Section 8.1, FR-APP-04).
 *
 * <p>Transitions:
 * <pre>
 *   Applied     → Assessment | Shortlisted | Rejected | Withdrawn
 *   Assessment  → Shortlisted | Rejected | Withdrawn
 *   Shortlisted → Interview | Rejected | Withdrawn
 *   Interview   → Selected | Rejected | Withdrawn
 *   Selected / Rejected / Withdrawn → (final)
 * </pre>
 */
public enum ApplicationStatus {
    APPLIED,
    ASSESSMENT,
    SHORTLISTED,
    INTERVIEW,
    SELECTED,
    REJECTED,
    WITHDRAWN;

    /** Returns true if this status is a final state (BR-05). */
    public boolean isFinal() {
        return this == SELECTED || this == REJECTED || this == WITHDRAWN;
    }

    /** Returns true if the student is allowed to withdraw from this status (FR-APP-06). */
    public boolean canWithdraw() {
        return !isFinal();
    }
}
