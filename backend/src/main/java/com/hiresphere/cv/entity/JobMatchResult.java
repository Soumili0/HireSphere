package com.hiresphere.cv.entity;

import com.hiresphere.job.entity.Job;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Stored result of one CV-analysis run (FR-CV-11, SRS Section 6.2).
 *
 * <p>{@code job} is nullable when the student pasted a job description (source_type = PASTED).
 * ATS result, match % and eligibility are always three separate values (BR-06).
 */
@Entity
@Table(name = "job_match_results")
public class JobMatchResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "match_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resume_id", nullable = false)
    private Resume resume;

    /** Nullable — empty when job description was pasted (C-04 fix in SRS v1.1). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id")
    private Job job;

    /** PASTED | VACANCY | PUBLISHED */
    @Column(name = "source_type", nullable = false)
    private String sourceType;

    /** Pasted job description text (used when sourceType = PASTED). */
    @Column(name = "jd_text", columnDefinition = "TEXT")
    private String jdText;

    /** 0–100, calculated by the 55/20/25 rule-based formula (Section 8.2). */
    @Column(name = "match_percent", nullable = false)
    private int matchPercent;

    /** Indicative ATS readability score 0–100 (FR-CV-08). */
    @Column(name = "ats_score", nullable = false)
    private int atsScore;

    /** Whether the student meets the job's explicit eligibility criteria (FR-CV-07). */
    @Column(nullable = false)
    private boolean eligible;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    // getters / setters

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Resume getResume() { return resume; }
    public void setResume(Resume resume) { this.resume = resume; }

    public Job getJob() { return job; }
    public void setJob(Job job) { this.job = job; }

    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }

    public String getJdText() { return jdText; }
    public void setJdText(String jdText) { this.jdText = jdText; }

    public int getMatchPercent() { return matchPercent; }
    public void setMatchPercent(int matchPercent) { this.matchPercent = matchPercent; }

    public int getAtsScore() { return atsScore; }
    public void setAtsScore(int atsScore) { this.atsScore = atsScore; }

    public boolean isEligible() { return eligible; }
    public void setEligible(boolean eligible) { this.eligible = eligible; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
