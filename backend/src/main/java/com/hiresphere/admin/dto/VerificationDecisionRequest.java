package com.hiresphere.admin.dto;

/**
 * Request body for approving or rejecting a company registration (FR-ADM-02, FR-ADM-10).
 * {@code reason} is required when rejecting; optional when approving.
 */
public class VerificationDecisionRequest {

    /** Optional for approve, required for reject/suspend. */
    private String reason;

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
