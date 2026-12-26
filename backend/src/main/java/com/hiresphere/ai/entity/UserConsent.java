package com.hiresphere.ai.entity;

import com.hiresphere.auth.entity.User;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Stores AI-use consent per user (FR-CV-15, NFR-PRV-01).
 *
 * <p>No CV or interview content is sent to the external AI service until the
 * student has explicitly granted consent. Only rule-based results are shown
 * without consent.
 */
@Entity
@Table(name = "user_consents",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "consent_type"}))
public class UserConsent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "consent_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** e.g. "AI_FEATURES" */
    @Column(name = "consent_type", nullable = false)
    private String consentType;

    @Column(name = "granted_at", nullable = false)
    private LocalDateTime grantedAt;

    @PrePersist
    protected void onCreate() { if (grantedAt == null) grantedAt = LocalDateTime.now(); }

    // getters / setters

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getConsentType() { return consentType; }
    public void setConsentType(String consentType) { this.consentType = consentType; }

    public LocalDateTime getGrantedAt() { return grantedAt; }
    public void setGrantedAt(LocalDateTime grantedAt) { this.grantedAt = grantedAt; }
}
