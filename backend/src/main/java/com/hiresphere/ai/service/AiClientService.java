package com.hiresphere.ai.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

/**
 * HTTP client for the external AI provider (TBD-01).
 *
 * <p>Uses the OpenAI-compatible chat-completion API (also compatible with
 * Groq, Mistral, etc.). When the AI service is unavailable, methods return an
 * empty flux — callers must handle this gracefully (NFR-REL-01, FR-CV-14).
 *
 * <p>Only the data needed for the AI task is sent; passwords, tokens and
 * unrelated personal data are never included (NFR-PRV-02).
 */
@Service
public class AiClientService {

    private static final Logger log = LoggerFactory.getLogger(AiClientService.class);

    @Value("${app.ai.api-url:}")
    private String apiUrl;

    @Value("${app.ai.api-key:}")
    private String apiKey;

    private static final String MODEL = "gpt-4o-mini"; // override in properties if needed

    /**
     * Sends a prompt and streams back the response text chunks (NFR-PERF-04b).
     * Returns an empty Flux if the AI provider is not configured.
     */
    public Flux<String> streamCompletion(String systemPrompt, String userPrompt) {
        if (apiUrl == null || apiUrl.isBlank() || apiKey == null || apiKey.isBlank()) {
            log.warn("AI provider not configured — returning empty stream");
            return Flux.empty();
        }

        WebClient client = WebClient.builder()
                .baseUrl(apiUrl)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();

        Map<String, Object> body = Map.of(
                "model", MODEL,
                "stream", true,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                )
        );

        return client.post()
                .uri("/chat/completions")
                .bodyValue(body)
                .retrieve()
                .bodyToFlux(String.class)
                .filter(line -> line.startsWith("data: ") && !line.contains("[DONE]"))
                .map(line -> {
                    // Extract delta content from SSE line
                    try {
                        String json = line.substring(6).trim();
                        // Simple extraction — works for OpenAI-compatible APIs
                        int idx = json.indexOf("\"content\":\"");
                        if (idx < 0) return "";
                        int start = idx + 11;
                        int end = json.indexOf("\"", start);
                        if (end < 0) return "";
                        return json.substring(start, end)
                                .replace("\\n", "\n").replace("\\\"", "\"");
                    } catch (Exception e) {
                        return "";
                    }
                })
                .filter(s -> !s.isEmpty())
                .onErrorResume(e -> {
                    log.error("AI streaming error: {}", e.getMessage());
                    return Flux.empty();
                });
    }

    /**
     * Non-streaming call — collects the full response as a single string.
     * Used for async background tasks stored in MySQL (NFR-PERF-04e).
     */
    public String completeBlocking(String systemPrompt, String userPrompt) {
        if (apiUrl == null || apiUrl.isBlank() || apiKey == null || apiKey.isBlank()) {
            return null; // AI not configured
        }
        try {
            StringBuilder sb = new StringBuilder();
            streamCompletion(systemPrompt, userPrompt)
                    .timeout(java.time.Duration.ofSeconds(30))
                    .toStream()
                    .forEach(sb::append);
            return sb.isEmpty() ? null : sb.toString();
        } catch (Exception e) {
            log.error("AI blocking call failed: {}", e.getMessage());
            return null;
        }
    }
}
