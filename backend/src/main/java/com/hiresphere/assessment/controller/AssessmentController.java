package com.hiresphere.assessment.controller;

import com.hiresphere.assessment.dto.*;
import com.hiresphere.assessment.service.AssessmentService;
import com.hiresphere.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Assessment endpoints (FR-TST-01 to FR-TST-07).
 *
 * Company: create test, assign test, view results.
 * Student: get assigned tests, submit attempt, practice mode.
 * Admin: manage question bank.
 */
@RestController
@RequestMapping("/api/assessments")
@Tag(name = "Assessments", description = "MCQ tests and practice mode")
public class AssessmentController {

    private final AssessmentService assessmentService;

    public AssessmentController(AssessmentService assessmentService) {
        this.assessmentService = assessmentService;
    }

    // --- Company: create and assign ---

    @PostMapping("/tests")
    @PreAuthorize("hasRole('COMPANY')")
    @Operation(summary = "Create a test for a job", description = "FR-TST-01")
    public ResponseEntity<ApiResponse<TestDto>> createTest(
            @Valid @RequestBody CreateTestRequest req, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(assessmentService.createTest(auth.getName(), req)));
    }

    @PostMapping("/tests/{testId}/assign/{applicationId}")
    @PreAuthorize("hasRole('COMPANY')")
    @Operation(summary = "Assign test to an applicant", description = "FR-TST-02")
    public ResponseEntity<ApiResponse<Void>> assignTest(
            @PathVariable Long testId, @PathVariable Long applicationId, Authentication auth) {
        assessmentService.assignTest(auth.getName(), testId, applicationId);
        return ResponseEntity.ok(ApiResponse.ok("Test assigned", null));
    }

    @GetMapping("/tests/job/{jobId}/results")
    @PreAuthorize("hasRole('COMPANY')")
    @Operation(summary = "View test results for all applicants", description = "FR-TST-06")
    public ResponseEntity<ApiResponse<List<TestAttemptDto>>> getResultsForJob(
            @PathVariable Long jobId, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(assessmentService.getResultsForJob(auth.getName(), jobId)));
    }

    // --- Student: take test ---

    @GetMapping("/tests/assigned")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Get assigned tests for the student", description = "FR-TST-03")
    public ResponseEntity<ApiResponse<List<TestDto>>> getAssignedTests(Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(assessmentService.getAssignedTests(auth.getName())));
    }

    @PostMapping("/tests/{testId}/submit")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Submit a test attempt", description = "FR-TST-03, FR-TST-04, BR-08")
    public ResponseEntity<ApiResponse<TestAttemptDto>> submitAttempt(
            @PathVariable Long testId,
            @RequestBody SubmitAttemptRequest req,
            Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(assessmentService.submitAttempt(auth.getName(), testId, req)));
    }

    // --- Practice mode (FR-TST-07) ---

    @GetMapping("/practice")
    @PreAuthorize("hasRole('STUDENT')")
    @Operation(summary = "Practice MCQs by topic and difficulty", description = "FR-TST-07")
    public ResponseEntity<ApiResponse<List<QuestionDto>>> getPracticeQuestions(
            @RequestParam(required = false) String topic,
            @RequestParam(required = false) String difficulty) {
        return ResponseEntity.ok(ApiResponse.ok(assessmentService.getPracticeQuestions(topic, difficulty)));
    }

    // --- Admin: question bank ---

    @PostMapping("/questions")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Add a question to the question bank", description = "FR-ADM-04")
    public ResponseEntity<ApiResponse<QuestionDto>> addQuestion(
            @RequestBody QuestionDto dto, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(assessmentService.addQuestion(dto)));
    }

    @DeleteMapping("/questions/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete a question", description = "FR-ADM-04")
    public ResponseEntity<ApiResponse<Void>> deleteQuestion(@PathVariable Long id) {
        assessmentService.deleteQuestion(id);
        return ResponseEntity.ok(ApiResponse.ok("Question deleted", null));
    }

    @GetMapping("/questions")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List all questions", description = "FR-ADM-04")
    public ResponseEntity<ApiResponse<List<QuestionDto>>> listQuestions() {
        return ResponseEntity.ok(ApiResponse.ok(assessmentService.listQuestions()));
    }
}
