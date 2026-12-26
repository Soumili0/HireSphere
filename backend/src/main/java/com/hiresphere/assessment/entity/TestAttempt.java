package com.hiresphere.assessment.entity;

import com.hiresphere.student.entity.StudentProfile;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * One attempt at an assigned test (FR-TST-03, FR-TST-04, FR-TST-05).
 * Auto-submits when time ends (BR-08).
 */
@Entity
@Table(name = "test_attempts",
        uniqueConstraints = @UniqueConstraint(columnNames = {"test_id", "student_id"}))
public class TestAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "attempt_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "test_id", nullable = false)
    private Test test;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private StudentProfile student;

    @Column(nullable = false)
    private int score;

    /** JSON map questionId → selectedAnswer. */
    @Column(columnDefinition = "TEXT")
    private String answers;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private LocalDateTime submittedAt;

    @PrePersist
    protected void onCreate() { submittedAt = LocalDateTime.now(); }

    // getters / setters

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Test getTest() { return test; }
    public void setTest(Test test) { this.test = test; }
    public StudentProfile getStudent() { return student; }
    public void setStudent(StudentProfile student) { this.student = student; }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public String getAnswers() { return answers; }
    public void setAnswers(String answers) { this.answers = answers; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
}
