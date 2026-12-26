package com.hiresphere.ai.controller;

import com.hiresphere.ai.service.AiService;
import com.hiresphere.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.Map;

/**
 * AI feature endpoints — consent, task polling, SSE streams, and async task creation.
 *
 * <p>Endpoints:
 * <ul>
 *   <li>POST /api/ai/consent                     — grant AI consent (FR-CV-15)</li>
 *   <li>GET  /api/ai/consent                     — check consent</li>
 *   <li>POST /api/ai/cv-suggestions              — create async CV suggestion task (202)</li>
 *   <li>GET  /api/tasks/{id}                     — poll task result (NFR-PERF-04e)</li>
 *   <li>GET  /api/ai/chat/stream                 — chatbot SSE (FR-BOT-01)</li>
 *   <li>GET  /api/ai/interview/question/stream   — interview question SSE (FR-INT-02)</li>
 *   <li>GET  /api/ai/interview/feedback/stream   — interview feedback SSE (FR-INT-04)</li>
 * </ul>
 *
 * <p>All SSE endpoints use text/event-stream and require an Authorization header,
 * so the frontend uses a fetch-based SSE client (NFR-PERF-04f).
 */
@RestController
@PreAuthorize("isAuthenticated()")
@Tag(name = "AI Features", description = "AI suggestions, chatbot and mock interview")
public class AiController {

    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    // --- Consent ---

    @PostMapping("/api/ai/consent")
    @Operation(summary = "Grant AI-use consent", description = "FR-CV-15, NFR-PRV-01")
    public ResponseEntity<ApiResponse<Void>> grantConsent(Authentication auth) {
        aiService.grantConsent(auth.getName());
        return ResponseEntity.ok(ApiResponse.ok("Consent granted", null));
    }

    @GetMapping("/api/ai/consent")
    @Operation(summary = "Check whether the user has given AI consent")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> checkConsent(Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(Map.of("hasConsent", aiService.hasConsent(auth.getName()))));
    }

    // --- CV suggestions (async task) ---

    @PostMapping("/api/ai/cv-suggestions")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Start async CV improvement suggestions", description = "FR-CV-09, NFR-PERF-04a")
    public ResponseEntity<ApiResponse<Map<String, Long>>> createCvSuggestionTask(
            @RequestParam Long matchResultId,
            Authentication auth) {
        Long taskId = aiService.createCvSuggestionTask(auth.getName(), matchResultId);
        return ResponseEntity.accepted()
                .body(ApiResponse.ok("Task queued", Map.of("taskId", taskId)));
    }

    // --- Task polling ---

    @GetMapping("/api/tasks/{id}")
    @Operation(summary = "Poll async task result", description = "NFR-PERF-04e, NFR-SEC-11")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getTask(
            @PathVariable Long id, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(aiService.getTask(auth.getName(), id)));
    }

    // --- SSE: Chatbot (FR-BOT-01, NFR-PERF-04b) ---

    @GetMapping(value = "/api/ai/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Stream chatbot response via SSE", description = "FR-BOT-01, NFR-PERF-04b")
    public Flux<String> streamChatbot(
            @RequestParam String question,
            @RequestParam(required = false) String history,
            Authentication auth) {
        return aiService.streamChatbot(auth.getName(), question, history)
                .map(chunk -> "data: " + chunk + "\n\n")
                .concatWith(Flux.just("data: [DONE]\n\n"))
                .onErrorResume(e -> Flux.just("data: [ERROR] " + e.getMessage() + "\n\n"));
    }

    // --- SSE: Interview question (FR-INT-02) ---

    @GetMapping(value = "/api/ai/interview/question/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Stream an interview question", description = "FR-INT-02")
    public Flux<String> streamInterviewQuestion(
            @RequestParam String role,
            @RequestParam(defaultValue = "HR") String type,
            Authentication auth) {
        return aiService.streamInterviewQuestion(auth.getName(), role, type)
                .map(chunk -> "data: " + chunk + "\n\n")
                .concatWith(Flux.just("data: [DONE]\n\n"))
                .onErrorResume(e -> Flux.just("data: [ERROR] " + e.getMessage() + "\n\n"));
    }

    // --- SSE: Interview feedback (FR-INT-04) ---

    @GetMapping(value = "/api/ai/interview/feedback/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Stream AI feedback on an interview answer", description = "FR-INT-04, NFR-PERF-04b")
    public Flux<String> streamInterviewFeedback(
            @RequestParam String question,
            @RequestParam String answer,
            Authentication auth) {
        return aiService.streamInterviewFeedback(auth.getName(), question, answer)
                .map(chunk -> "data: " + chunk + "\n\n")
                .concatWith(Flux.just("data: [DONE]\n\n"))
                .onErrorResume(e -> Flux.just("data: [ERROR] " + e.getMessage() + "\n\n"));
    }
}
