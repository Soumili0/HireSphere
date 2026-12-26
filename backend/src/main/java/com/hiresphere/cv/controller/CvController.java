package com.hiresphere.cv.controller;

import com.hiresphere.common.dto.ApiResponse;
import com.hiresphere.cv.dto.*;
import com.hiresphere.cv.service.CvAnalyzerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * CV Analyzer endpoints (Phase 3, FR-CV-01 to FR-CV-15).
 *
 * <ul>
 *   <li>POST /api/cv/upload                — upload PDF (FR-CV-01)</li>
 *   <li>GET  /api/cv/resumes               — list uploaded CVs</li>
 *   <li>POST /api/cv/analyze/job           — Case 1: CV vs JD (FR-CV-03)</li>
 *   <li>POST /api/cv/analyze/all-jobs      — Case 2: CV vs all jobs (FR-CV-04)</li>
 *   <li>GET  /api/cv/history               — past results (FR-CV-11)</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/cv")
@PreAuthorize("hasRole('STUDENT')")
@Tag(name = "CV Analyzer", description = "Smart CV analysis and job matching")
public class CvController {

    private final CvAnalyzerService cvService;

    public CvController(CvAnalyzerService cvService) {
        this.cvService = cvService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a CV (PDF, max 5 MB)", description = "FR-CV-01, BR-07")
    public ResponseEntity<ApiResponse<ResumeDto>> upload(
            @RequestParam("file") MultipartFile file,
            Authentication auth) throws IOException {
        return ResponseEntity.ok(ApiResponse.ok("CV uploaded", cvService.uploadCv(auth.getName(), file)));
    }

    @GetMapping("/resumes")
    @Operation(summary = "List all CVs uploaded by the student")
    public ResponseEntity<ApiResponse<List<ResumeDto>>> getResumes(Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(cvService.getStudentResumes(auth.getName())));
    }

    @PostMapping("/analyze/job")
    @Operation(summary = "Analyze CV vs a specific job description (Case 1)", description = "FR-CV-03, FR-CV-05 to FR-CV-09")
    public ResponseEntity<ApiResponse<CvAnalysisResponse>> analyzeVsJob(
            @RequestParam Long resumeId,
            @RequestParam(required = false) Long jobId,
            @RequestParam(required = false) String pastedJd,
            Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(
                cvService.analyzeVsJd(auth.getName(), resumeId, jobId, pastedJd)));
    }

    @PostMapping("/analyze/all-jobs")
    @Operation(summary = "Match CV against all published jobs (Case 2)", description = "FR-CV-04, FR-CV-10")
    public ResponseEntity<ApiResponse<List<CvAnalysisResponse>>> analyzeVsAllJobs(
            @RequestParam Long resumeId,
            Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(
                cvService.analyzeVsAllJobs(auth.getName(), resumeId)));
    }

    @GetMapping("/history")
    @Operation(summary = "Get past CV analysis results", description = "FR-CV-11")
    public ResponseEntity<ApiResponse<List<CvAnalysisResponse>>> getHistory(Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(cvService.getPastResults(auth.getName())));
    }
}
