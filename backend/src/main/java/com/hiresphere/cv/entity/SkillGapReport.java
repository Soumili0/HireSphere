package com.hiresphere.cv.entity;

import jakarta.persistence.*;

/**
 * Skill-gap report linked to a {@link JobMatchResult} (FR-CV-06, FR-CV-11).
 * Stores the JSON-serialised missing skills and AI suggestions.
 */
@Entity
@Table(name = "skill_gap_reports")
public class SkillGapReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "report_id")
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false, unique = true)
    private JobMatchResult matchResult;

    /** Comma-separated missing required skills. */
    @Column(name = "missing_skills", columnDefinition = "TEXT")
    private String missingSkills;

    /** AI-generated suggestions (nullable until async call completes). */
    @Column(columnDefinition = "TEXT")
    private String suggestions;

    // getters / setters

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public JobMatchResult getMatchResult() { return matchResult; }
    public void setMatchResult(JobMatchResult matchResult) { this.matchResult = matchResult; }

    public String getMissingSkills() { return missingSkills; }
    public void setMissingSkills(String missingSkills) { this.missingSkills = missingSkills; }

    public String getSuggestions() { return suggestions; }
    public void setSuggestions(String suggestions) { this.suggestions = suggestions; }
}
