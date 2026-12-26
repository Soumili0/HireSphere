package com.hiresphere.assessment.entity;

import com.hiresphere.job.entity.Job;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

/**
 * A timed MCQ test created by a company for a job (FR-TST-01).
 */
@Entity
@Table(name = "tests")
public class Test {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "test_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;

    @Column(nullable = false)
    private String title;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @ManyToMany
    @JoinTable(name = "test_questions",
               joinColumns = @JoinColumn(name = "test_id"),
               inverseJoinColumns = @JoinColumn(name = "question_id"))
    private List<QuestionBank> questions = new ArrayList<>();

    // getters / setters

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Job getJob() { return job; }
    public void setJob(Job job) { this.job = job; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public int getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(int durationMinutes) { this.durationMinutes = durationMinutes; }
    public List<QuestionBank> getQuestions() { return questions; }
    public void setQuestions(List<QuestionBank> questions) { this.questions = questions; }
}
