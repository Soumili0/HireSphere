package com.hiresphere.ai.service;

import com.hiresphere.ai.entity.UserConsent;
import com.hiresphere.ai.repository.UserConsentRepository;
import com.hiresphere.asynctasks.entity.AsyncTask;
import com.hiresphere.asynctasks.entity.TaskStatus;
import com.hiresphere.asynctasks.repository.AsyncTaskRepository;
import com.hiresphere.auth.entity.User;
import com.hiresphere.auth.repository.UserRepository;
import com.hiresphere.common.exception.BadRequestException;
import com.hiresphere.common.exception.ResourceNotFoundException;
import com.hiresphere.cv.repository.JobMatchResultRepository;
import com.hiresphere.cv.repository.SkillGapReportRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * AI feature orchestration — CV suggestions, interview feedback, chatbot (Phase 3 & 4).
 *
 * <p>Implements the asynchronous AI operation pattern (NFR-PERF-04a–04f):
 * <ol>
 *   <li>POST creates a task record in MySQL and returns 202 with taskId</li>
 *   <li>Background thread calls the AI provider and stores the result</li>
 *   <li>SSE endpoint streams chunks to the browser as they arrive</li>
 *   <li>GET /api/tasks/{id} retrieves the final result after reconnect</li>
 * </ol>
 *
 * <p>No AI call is made without consent (FR-CV-15, NFR-PRV-01).
 */
@Service
public class AiService {

    private static final Logger log = LoggerFactory.getLogger(AiService.class);
    private static final String CONSENT_TYPE = "AI_FEATURES";

    private final AiClientService aiClient;
    private final AsyncTaskRepository taskRepository;
    private final UserConsentRepository consentRepository;
    private final UserRepository userRepository;
    private final JobMatchResultRepository matchResultRepository;
    private final SkillGapReportRepository skillGapReportRepository;

    public AiService(AiClientService aiClient,
                     AsyncTaskRepository taskRepository,
                     UserConsentRepository consentRepository,
                     UserRepository userRepository,
                     JobMatchResultRepository matchResultRepository,
                     SkillGapReportRepository skillGapReportRepository) {
        this.aiClient = aiClient;
        this.taskRepository = taskRepository;
        this.consentRepository = consentRepository;
        this.userRepository = userRepository;
        this.matchResultRepository = matchResultRepository;
        this.skillGapReportRepository = skillGapReportRepository;
    }

    // -------------------------------------------------------------------------
    // User consent (FR-CV-15)
    // -------------------------------------------------------------------------

    /** Grant AI consent — called once before first AI feature use. */
    @Transactional
    public void grantConsent(String email) {
        User user = getUser(email);
        if (consentRepository.findByUserIdAndConsentType(user.getId(), CONSENT_TYPE).isEmpty()) {
            UserConsent c = new UserConsent();
            c.setUser(user);
            c.setConsentType(CONSENT_TYPE);
            consentRepository.save(c);
        }
    }

    /** Check whether the user has given AI consent. */
    public boolean hasConsent(String email) {
        User user = getUser(email);
        return consentRepository.findByUserIdAndConsentType(user.getId(), CONSENT_TYPE).isPresent();
    }

    // -------------------------------------------------------------------------
    // CV suggestion task (FR-CV-09, NFR-PERF-04a)
    // -------------------------------------------------------------------------

    /**
     * Creates a task record and kicks off background processing.
     * Returns the task ID immediately (202 pattern).
     */
    @Transactional
    public Long createCvSuggestionTask(String email, Long matchResultId) {
        checkConsent(email);
        User user = getUser(email);
        var matchResult = matchResultRepository.findById(matchResultId)
                .orElseThrow(() -> new ResourceNotFoundException("Match result not found"));

        AsyncTask task = new AsyncTask();
        task.setUser(user);
        task.setTaskType("CV_SUGGESTION");
        task.setStatus(TaskStatus.PENDING);
        task.setReferenceId(matchResultId);
        task = taskRepository.save(task);

        runCvSuggestionAsync(task.getId(), matchResult.getResume().getExtractedText(),
                matchResult.getJdText() != null ? matchResult.getJdText()
                        : (matchResult.getJob() != null ? matchResult.getJob().getTitle() + " " + matchResult.getJob().getDescription() : ""));
        return task.getId();
    }

    @Async
    public void runCvSuggestionAsync(Long taskId, String cvText, String jdText) {
        AsyncTask task = taskRepository.findById(taskId).orElse(null);
        if (task == null) return;
        task.setStatus(TaskStatus.RUNNING);
        taskRepository.save(task);

        String system = "You are a career coach. Analyze the CV against the job description and give concise, actionable suggestions to improve the CV, fill skill gaps, and add relevant projects or certifications. Label AI output clearly as a recommendation, not a guarantee.";
        String prompt = "CV text:\n" + truncate(cvText, 2000) + "\n\nJob Description:\n" + truncate(jdText, 1000) + "\n\nProvide improvement suggestions.";

        String result = aiClient.completeBlocking(system, prompt);

        task.setStatus(result != null ? TaskStatus.COMPLETED : TaskStatus.FAILED);
        task.setResultText(result);
        task.setErrorMessage(result == null ? "AI service unavailable or timed out" : null);
        task.setCompletedAt(LocalDateTime.now());
        taskRepository.save(task);

        // Store suggestions in skill-gap report
        if (result != null) {
            Long matchResultId = task.getReferenceId();
            skillGapReportRepository.findByMatchResultId(matchResultId).ifPresent(gap -> {
                gap.setSuggestions(result);
                skillGapReportRepository.save(gap);
            });
        }
    }

    // -------------------------------------------------------------------------
    // SSE streaming for chatbot and interview (NFR-PERF-04b)
    // -------------------------------------------------------------------------

    /**
     * Streams chatbot response chunks as a Flux<String> for SSE delivery (FR-BOT-01).
     * Returns Flux.empty() if AI is unavailable or consent not given (FR-BOT-04, FR-CV-14).
     */
    public Flux<String> streamChatbot(String email, String question, String recentHistory) {
        if (!hasConsent(email)) return Flux.just("[NO_CONSENT]");
        String system = "You are a helpful AI career advisor. Provide concise, practical guidance on careers, CVs, interviews, and job searching. Clearly label responses as AI-generated guidance, not guarantees.";
        String prompt = recentHistory != null && !recentHistory.isBlank()
                ? "Recent conversation:\n" + recentHistory + "\n\nStudent question: " + question
                : question;
        return aiClient.streamCompletion(system, prompt);
    }

    /**
     * Generates an interview question for the given role and type (FR-INT-02).
     */
    public Flux<String> streamInterviewQuestion(String email, String role, String type) {
        if (!hasConsent(email)) return Flux.just("[NO_CONSENT]");
        String system = "You are an experienced interviewer. Generate a single " + type + " interview question for the role of " + role + ". Return only the question text.";
        return aiClient.streamCompletion(system, "Generate one interview question.");
    }

    /**
     * Streams AI feedback on an interview answer (FR-INT-04, NFR-PERF-04b).
     */
    public Flux<String> streamInterviewFeedback(String email, String question, String answer) {
        if (!hasConsent(email)) return Flux.just("[NO_CONSENT]");
        String system = "You are an experienced interviewer providing constructive feedback. Assess the answer for relevance, completeness and clarity. Give specific improvement suggestions. Label as a recommendation, not a guarantee.";
        String prompt = "Question: " + question + "\n\nAnswer: " + answer + "\n\nProvide feedback.";
        return aiClient.streamCompletion(system, prompt);
    }

    // -------------------------------------------------------------------------
    // Task polling (NFR-PERF-04e)
    // -------------------------------------------------------------------------

    /**
     * Returns task status and result — allows the client to retrieve after page refresh.
     * Verifies task ownership (NFR-SEC-11).
     */
    public Map<String, Object> getTask(String email, Long taskId) {
        User user = getUser(email);
        AsyncTask task = taskRepository.findByIdAndUserId(taskId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));
        return Map.of(
                "taskId", task.getId(),
                "status", task.getStatus().name(),
                "result", task.getResultText() != null ? task.getResultText() : "",
                "error", task.getErrorMessage() != null ? task.getErrorMessage() : "",
                "createdAt", task.getCreatedAt().toString()
        );
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private void checkConsent(String email) {
        if (!hasConsent(email))
            throw new BadRequestException("AI consent is required. Please grant consent before using AI features. (FR-CV-15)");
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private String truncate(String text, int maxChars) {
        if (text == null) return "";
        return text.length() > maxChars ? text.substring(0, maxChars) + "…" : text;
    }
}
