package com.hiresphere.job.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Student's report request against a job (FR-JOB-11).
 */
public class ReportJobRequest {

    @NotBlank(message = "Reason is required")
    private String reason;

    private String comment;

    // --- getters / setters ---

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
}
