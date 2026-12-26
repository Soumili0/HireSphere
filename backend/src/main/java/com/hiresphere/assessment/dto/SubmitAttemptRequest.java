package com.hiresphere.assessment.dto;

import java.util.Map;

/**
 * Student's answers when submitting a test (FR-TST-03, FR-TST-04).
 * answers: map of questionId → selected option string
 */
public class SubmitAttemptRequest {
    private Map<String, String> answers;

    public Map<String, String> getAnswers() { return answers; }
    public void setAnswers(Map<String, String> answers) { this.answers = answers; }
}
