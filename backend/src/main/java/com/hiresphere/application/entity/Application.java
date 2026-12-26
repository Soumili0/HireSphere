package com.hiresphere.application.entity;

import com.hiresphere.job.entity.Job;
import com.hiresphere.student.entity.StudentProfile;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Application entity (SRS Section 6.2, FR-APP-01 to FR-APP-08).
 *
 * <p>The (student_id, job_id) pair is unique, so a withdrawn application
 * cannot be re-submitted (BR-02, C-01 fix in SRS v1.1).
 *
 * <p>{@code offeredRole} and {@code offeredPackage} are only set when
 * status becomes SELECTED (FR-COM-05, DR-08).
 */
@Entity
@Table(name = "applications",
        uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "job_id"}))
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "application_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private StudentProfile student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApplicationStatus status;

    @Column(name = "applied_at", nullable = false, updatable = false)
    private LocalDateTime appliedAt;

    /** Set only when status = SELECTED (FR-COM-05). */
    @Column(name = "offered_role")
    private String offeredRole;

    /** CTC in LPA, set only when status = SELECTED. */
    @Column(name = "offered_package", precision = 6, scale = 2)
    private BigDecimal offeredPackage;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        appliedAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // --- getters / setters ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public StudentProfile getStudent() { return student; }
    public void setStudent(StudentProfile student) { this.student = student; }

    public Job getJob() { return job; }
    public void setJob(Job job) { this.job = job; }

    public ApplicationStatus getStatus() { return status; }
    public void setStatus(ApplicationStatus status) { this.status = status; }

    public LocalDateTime getAppliedAt() { return appliedAt; }
    public void setAppliedAt(LocalDateTime appliedAt) { this.appliedAt = appliedAt; }

    public String getOfferedRole() { return offeredRole; }
    public void setOfferedRole(String offeredRole) { this.offeredRole = offeredRole; }

    public BigDecimal getOfferedPackage() { return offeredPackage; }
    public void setOfferedPackage(BigDecimal offeredPackage) { this.offeredPackage = offeredPackage; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
