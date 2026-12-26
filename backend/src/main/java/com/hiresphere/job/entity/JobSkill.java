package com.hiresphere.job.entity;

import jakarta.persistence.*;

/**
 * A required or preferred skill for a job posting (FR-JOB-01).
 *
 * <p>Every job must have at least one required skill (BR-01 guard in service layer).
 */
@Entity
@Table(name = "job_skills")
public class JobSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @Column(name = "skill_name", nullable = false)
    private String skillName;

    /** True = required skill (55% weight); false = preferred skill (20% weight). Section 8.2 */
    @Column(name = "is_required", nullable = false)
    private boolean required;

    // --- getters / setters ---

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Job getJob() { return job; }
    public void setJob(Job job) { this.job = job; }

    public String getSkillName() { return skillName; }
    public void setSkillName(String skillName) { this.skillName = skillName; }

    public boolean isRequired() { return required; }
    public void setRequired(boolean required) { this.required = required; }
}
