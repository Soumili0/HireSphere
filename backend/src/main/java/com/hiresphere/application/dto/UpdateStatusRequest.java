package com.hiresphere.application.dto;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

/**
 * Request to change an application's status (FR-CAM-03).
 *
 * <p>When the new status is SELECTED, {@code offeredRole} and {@code offeredPackage}
 * are required (FR-COM-05).
 */
public class UpdateStatusRequest {

    @NotBlank(message = "Status is required")
    private String status;

    /** Required when status = SELECTED (FR-COM-05). */
    private String offeredRole;

    /** CTC in LPA, required when status = SELECTED. */
    private BigDecimal offeredPackage;

    // --- getters / setters ---

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getOfferedRole() { return offeredRole; }
    public void setOfferedRole(String offeredRole) { this.offeredRole = offeredRole; }

    public BigDecimal getOfferedPackage() { return offeredPackage; }
    public void setOfferedPackage(BigDecimal offeredPackage) { this.offeredPackage = offeredPackage; }
}
