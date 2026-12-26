package com.hiresphere.asynctasks.entity;

import com.hiresphere.auth.entity.User;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Persisted async task record (NFR-PERF-04a, NFR-PERF-04e, NFR-SCL-01).
 *
 * <p>State is kept in MySQL (not server memory) so the backend stays stateless
 * and results survive restarts. The client can retrieve any completed task via
 * GET /api/tasks/{id} after a page refresh or reconnect.
 */
@Entity
@Table(name = "async_tasks")
public class AsyncTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "task_id")
    private Long id;

    /** Owner — SSE/task endpoints verify ownership (NFR-SEC-11). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** CV_SUGGESTION | INTERVIEW_FEEDBACK | CHATBOT */
    @Column(name = "task_type", nullable = false)
    private String taskType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskStatus status;

    /** Reference entity ID (match_id, session_id, etc.). */
    @Column(name = "reference_id")
    private Long referenceId;

    /** Final result stored after AI call completes. */
    @Column(name = "result_text", columnDefinition = "TEXT")
    private String resultText;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    // getters / setters

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getTaskType() { return taskType; }
    public void setTaskType(String taskType) { this.taskType = taskType; }

    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) { this.status = status; }

    public Long getReferenceId() { return referenceId; }
    public void setReferenceId(Long referenceId) { this.referenceId = referenceId; }

    public String getResultText() { return resultText; }
    public void setResultText(String resultText) { this.resultText = resultText; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
}
