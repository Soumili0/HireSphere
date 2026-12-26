package com.hiresphere.job.entity;

/**
 * Job status lifecycle (SRS Section 8.4).
 *
 * <p>Transitions:
 * <ul>
 *   <li>Draft → Open | Pending_Review</li>
 *   <li>Pending_Review → Open | Removed</li>
 *   <li>Open → Closed | Hidden | Removed</li>
 *   <li>Hidden → Open | Removed</li>
 *   <li>Closed / Removed → None (final)</li>
 * </ul>
 */
public enum JobStatus {
    DRAFT,
    PENDING_REVIEW,
    OPEN,
    CLOSED,
    HIDDEN,
    REMOVED
}
