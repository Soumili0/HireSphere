package com.hiresphere.cv.service;

import com.hiresphere.auth.repository.UserRepository;
import com.hiresphere.common.exception.BadRequestException;
import com.hiresphere.common.exception.ResourceNotFoundException;
import com.hiresphere.cv.dto.*;
import com.hiresphere.cv.entity.*;
import com.hiresphere.cv.repository.*;
import com.hiresphere.job.entity.Job;
import com.hiresphere.job.entity.JobSkill;
import com.hiresphere.job.entity.JobStatus;
import com.hiresphere.job.repository.JobRepository;
import com.hiresphere.student.entity.StudentProfile;
import com.hiresphere.student.repository.StudentProfileRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;

/**
 * CV Analyzer — the core of the paper (Phase 3).
 *
 * <p>Implements FR-CV-01 to FR-CV-13 (rule-based portion):
 * <ul>
 *   <li>Upload and validate PDF (FR-CV-01)</li>
 *   <li>Extract text via Apache PDFBox (FR-CV-02)</li>
 *   <li>Identify skills from CV text (FR-CV-02)</li>
 *   <li>Case 1: analyze vs. a specific JD (FR-CV-03)</li>
 *   <li>Case 2: analyze vs. all published jobs (FR-CV-04)</li>
 *   <li>55/20/25 weighted match % (FR-CV-05, Section 8.2)</li>
 *   <li>Skill-gap report (FR-CV-06)</li>
 *   <li>Eligibility checklist (FR-CV-07)</li>
 *   <li>ATS readability indicator (FR-CV-08)</li>
 *   <li>Store each result (FR-CV-11)</li>
 *   <li>Disclaimer on every result (FR-CV-12)</li>
 *   <li>Scanned-PDF guidance (FR-CV-13)</li>
 * </ul>
 */
@Service
public class CvAnalyzerService {

    @Value("${app.file-storage.path:./uploads}")
    private String storagePath;

    @Value("${app.match.weight-required:0.55}")
    private double weightRequired;

    @Value("${app.match.weight-preferred:0.20}")
    private double weightPreferred;

    @Value("${app.match.weight-relevance:0.25}")
    private double weightRelevance;

    private final ResumeRepository resumeRepository;
    private final JobMatchResultRepository matchResultRepository;
    private final SkillGapReportRepository skillGapReportRepository;
    private final JobRepository jobRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final UserRepository userRepository;

    public CvAnalyzerService(ResumeRepository resumeRepository,
                              JobMatchResultRepository matchResultRepository,
                              SkillGapReportRepository skillGapReportRepository,
                              JobRepository jobRepository,
                              StudentProfileRepository studentProfileRepository,
                              UserRepository userRepository) {
        this.resumeRepository = resumeRepository;
        this.matchResultRepository = matchResultRepository;
        this.skillGapReportRepository = skillGapReportRepository;
        this.jobRepository = jobRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.userRepository = userRepository;
    }

    // -------------------------------------------------------------------------
    // Upload CV (FR-CV-01, FR-STU-04)
    // -------------------------------------------------------------------------

    @Transactional
    public ResumeDto uploadCv(String studentEmail, MultipartFile file) throws IOException {
        validatePdf(file);
        StudentProfile student = getStudent(studentEmail);

        // Store file outside web root (DR-02)
        String filename = UUID.randomUUID() + ".pdf";
        Path dir = Paths.get(storagePath, "cvs");
        Files.createDirectories(dir);
        Path dest = dir.resolve(filename);
        file.transferTo(dest.toFile());

        // Extract text (FR-CV-02)
        String text = extractPdfText(dest);

        Resume resume = new Resume();
        resume.setStudent(student);
        resume.setFilePath(dest.toString());
        resume.setOriginalName(file.getOriginalFilename());
        resume.setExtractedText(text);
        resume = resumeRepository.save(resume);
        return toResumeDto(resume);
    }

    /** Get all uploaded CVs for the student. */
    public List<ResumeDto> getStudentResumes(String studentEmail) {
        StudentProfile student = getStudent(studentEmail);
        return resumeRepository.findByStudentId(student.getId())
                .stream().map(this::toResumeDto).collect(Collectors.toList());
    }

    // -------------------------------------------------------------------------
    // Case 1: CV vs pasted/selected job description (FR-CV-03)
    // -------------------------------------------------------------------------

    @Transactional
    public CvAnalysisResponse analyzeVsJd(String studentEmail, Long resumeId,
                                           Long jobId, String pastedJd) {
        Resume resume = getResume(resumeId, studentEmail);
        if (resume.getExtractedText() == null || resume.getExtractedText().isBlank()) {
            throw new BadRequestException("Cannot extract text from this CV. Please upload a text-based PDF. (FR-CV-13)");
        }

        String jdText;
        Job job = null;
        String sourceType;

        if (jobId != null) {
            job = jobRepository.findById(jobId)
                    .orElseThrow(() -> new ResourceNotFoundException("Job not found"));
            jdText = job.getTitle() + " " + job.getDescription();
            sourceType = "VACANCY";
        } else if (pastedJd != null && !pastedJd.isBlank()) {
            jdText = pastedJd;
            sourceType = "PASTED";
        } else {
            throw new BadRequestException("Either jobId or pastedJd is required");
        }

        return runAnalysis(resume, job, jdText, sourceType,
                job != null ? job.getSkills() : Collections.emptyList(),
                studentEmail);
    }

    // -------------------------------------------------------------------------
    // Case 2: CV vs all published jobs (FR-CV-04)
    // -------------------------------------------------------------------------

    @Transactional
    public List<CvAnalysisResponse> analyzeVsAllJobs(String studentEmail, Long resumeId) {
        Resume resume = getResume(resumeId, studentEmail);
        if (resume.getExtractedText() == null || resume.getExtractedText().isBlank()) {
            throw new BadRequestException("Cannot extract text from this CV. Please upload a text-based PDF. (FR-CV-13)");
        }

        List<Job> openJobs = jobRepository.findByStatus(JobStatus.OPEN);
        if (openJobs.isEmpty()) throw new BadRequestException("No published jobs available to match against");

        return openJobs.stream()
                .map(j -> runAnalysis(resume, j,
                        j.getTitle() + " " + j.getDescription(),
                        "PUBLISHED", j.getSkills(), studentEmail))
                // FR-CV-10: order by match %
                .sorted(Comparator.comparingInt(CvAnalysisResponse::getMatchPercent).reversed())
                .collect(Collectors.toList());
    }

    /** Past analysis results for the student (FR-CV-11). */
    public List<CvAnalysisResponse> getPastResults(String studentEmail) {
        StudentProfile student = getStudent(studentEmail);
        return matchResultRepository.findByResumeStudentIdOrderByCreatedAtDesc(student.getId())
                .stream().map(this::toAnalysisResponse).collect(Collectors.toList());
    }

    // -------------------------------------------------------------------------
    // Core analysis engine
    // -------------------------------------------------------------------------

    private CvAnalysisResponse runAnalysis(Resume resume, Job job, String jdText,
                                            String sourceType, List<JobSkill> jobSkills,
                                            String studentEmail) {
        String cvText = resume.getExtractedText().toLowerCase();
        String jdLower = jdText.toLowerCase();

        // Extract CV skills by keyword matching against JD
        List<String> requiredSkills = jobSkills.stream()
                .filter(JobSkill::isRequired).map(s -> s.getSkillName().toLowerCase()).toList();
        List<String> preferredSkills = jobSkills.stream()
                .filter(s -> !s.isRequired()).map(s -> s.getSkillName().toLowerCase()).toList();

        List<String> matchedRequired = requiredSkills.stream()
                .filter(cvText::contains).collect(Collectors.toList());
        List<String> missingRequired = requiredSkills.stream()
                .filter(s -> !cvText.contains(s)).collect(Collectors.toList());
        List<String> matchedPreferred = preferredSkills.stream()
                .filter(cvText::contains).collect(Collectors.toList());

        double reqCoverage = requiredSkills.isEmpty() ? 1.0
                : (double) matchedRequired.size() / requiredSkills.size();
        double prefCoverage = preferredSkills.isEmpty() ? 0.0
                : (double) matchedPreferred.size() / preferredSkills.size();
        double relevance = computeRelevance(cvText, jdLower);

        // Weights: if no preferred skills, redistribute 20% to required (C-03 fix)
        double wr = preferredSkills.isEmpty() ? weightRequired + weightPreferred : weightRequired;
        double wp = preferredSkills.isEmpty() ? 0.0 : weightPreferred;
        double wrel = weightRelevance;

        int matchPct = (int) Math.round(wr * reqCoverage * 100
                + wp * prefCoverage * 100 + wrel * relevance * 100);
        matchPct = Math.min(100, Math.max(0, matchPct));

        // ATS readability (FR-CV-08)
        int atsScore = computeAtsScore(resume.getExtractedText());

        // Eligibility checklist (FR-CV-07)
        StudentProfile student = resume.getStudent();
        boolean eligible = checkEligibility(student, job);
        String eligibilityNote = buildEligibilityNote(student, job);

        // Persist result (FR-CV-11)
        JobMatchResult result = new JobMatchResult();
        result.setResume(resume);
        result.setJob(job);
        result.setSourceType(sourceType);
        result.setJdText(sourceType.equals("PASTED") ? jdText : null);
        result.setMatchPercent(matchPct);
        result.setAtsScore(atsScore);
        result.setEligible(eligible);
        result = matchResultRepository.save(result);

        // Skill-gap report (FR-CV-06)
        SkillGapReport gap = new SkillGapReport();
        gap.setMatchResult(result);
        gap.setMissingSkills(String.join(", ", missingRequired));
        skillGapReportRepository.save(gap);

        return buildResponse(result, matchedRequired, missingRequired,
                matchedPreferred, atsScore, eligible, eligibilityNote, job);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /** Relevance = keyword overlap between CV and JD (25% component). */
    private double computeRelevance(String cvText, String jdText) {
        Set<String> jdWords = Arrays.stream(jdText.split("\\W+"))
                .filter(w -> w.length() > 3).collect(Collectors.toSet());
        if (jdWords.isEmpty()) return 0.0;
        long matches = jdWords.stream().filter(cvText::contains).count();
        return Math.min(1.0, (double) matches / jdWords.size() * 2); // scale up
    }

    /**
     * ATS score based on structure indicators (FR-CV-08).
     * Checks for section headings, email, phone, links — simple heuristic.
     */
    private int computeAtsScore(String text) {
        int score = 50; // baseline
        String lower = text.toLowerCase();
        String[] headings = {"experience", "education", "skills", "projects",
                "certifications", "summary", "objective"};
        for (String h : headings) {
            if (lower.contains(h)) score += 5;
        }
        if (text.contains("@")) score += 5;   // email
        if (text.matches(".*\\d{10}.*")) score += 5; // phone
        if (lower.contains("github") || lower.contains("linkedin")) score += 5;
        return Math.min(100, score);
    }

    /** Eligibility check against job criteria (FR-CV-07). */
    private boolean checkEligibility(StudentProfile student, Job job) {
        if (job == null) return true;
        if (job.getMinCgpa() != null && student.getCgpa() != null
                && student.getCgpa() < job.getMinCgpa().doubleValue()) return false;
        if (job.getMinGraduationYear() != null && student.getGraduationYear() != null
                && student.getGraduationYear() < job.getMinGraduationYear()) return false;
        return true;
    }

    private String buildEligibilityNote(StudentProfile student, Job job) {
        if (job == null) return "No specific eligibility criteria to check.";
        List<String> notes = new ArrayList<>();
        if (job.getMinCgpa() != null) {
            if (student.getCgpa() == null) notes.add("CGPA: cannot be determined");
            else if (student.getCgpa() < job.getMinCgpa().doubleValue())
                notes.add("CGPA: ✗ (required ≥ " + job.getMinCgpa() + ", yours: " + student.getCgpa() + ")");
            else notes.add("CGPA: ✓");
        }
        if (job.getMinGraduationYear() != null) {
            if (student.getGraduationYear() == null) notes.add("Graduation year: cannot be determined");
            else if (student.getGraduationYear() < job.getMinGraduationYear())
                notes.add("Grad year: ✗ (required ≥ " + job.getMinGraduationYear() + ")");
            else notes.add("Grad year: ✓");
        }
        if (job.getRequiredDegree() != null && !job.getRequiredDegree().isBlank()) {
            if (student.getDegree() == null) notes.add("Degree: cannot be determined");
            else notes.add("Degree: (manual check recommended)");
        }
        return notes.isEmpty() ? "All checked criteria met." : String.join(" | ", notes);
    }

    private String extractPdfText(Path path) throws IOException {
        try (PDDocument doc = org.apache.pdfbox.Loader.loadPDF(path.toFile())) {
            return new PDFTextStripper().getText(doc);
        }
    }

    private void validatePdf(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BadRequestException("No file provided");
        String name = file.getOriginalFilename();
        if (name == null || !name.toLowerCase().endsWith(".pdf"))
            throw new BadRequestException("Only PDF files are accepted (BR-07)");
        if (file.getSize() > 5 * 1024 * 1024)
            throw new BadRequestException("CV must be 5 MB or less (BR-07)");
    }

    private Resume getResume(Long resumeId, String studentEmail) {
        StudentProfile student = getStudent(studentEmail);
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
        if (!resume.getStudent().getId().equals(student.getId()))
            throw new BadRequestException("You do not own this resume");
        return resume;
    }

    private StudentProfile getStudent(String email) {
        var user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return studentProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
    }

    // -------------------------------------------------------------------------
    // DTO builders
    // -------------------------------------------------------------------------

    private CvAnalysisResponse buildResponse(JobMatchResult result,
                                              List<String> matchedRequired,
                                              List<String> missingRequired,
                                              List<String> matchedPreferred,
                                              int atsScore, boolean eligible,
                                              String eligibilityNote, Job job) {
        CvAnalysisResponse r = new CvAnalysisResponse();
        r.setMatchResultId(result.getId());
        r.setMatchPercent(result.getMatchPercent());
        r.setAtsScore(atsScore);
        r.setEligible(eligible);
        r.setEligibilityNote(eligibilityNote);
        r.setMatchedRequiredSkills(matchedRequired);
        r.setMissingRequiredSkills(missingRequired);
        r.setMatchedPreferredSkills(matchedPreferred);
        r.setDisclaimer("Results are indicative and do not guarantee any ATS result, eligibility or selection. (FR-CV-12)");
        if (job != null) {
            r.setJobId(job.getId());
            r.setJobTitle(job.getTitle());
            r.setCompanyName(job.getCompany().getCompanyName());
        }
        r.setCreatedAt(result.getCreatedAt());
        return r;
    }

    private CvAnalysisResponse toAnalysisResponse(JobMatchResult result) {
        SkillGapReport gap = skillGapReportRepository.findByMatchResultId(result.getId()).orElse(null);
        CvAnalysisResponse r = new CvAnalysisResponse();
        r.setMatchResultId(result.getId());
        r.setMatchPercent(result.getMatchPercent());
        r.setAtsScore(result.getAtsScore());
        r.setEligible(result.isEligible());
        r.setDisclaimerText();
        if (gap != null) {
            String missing = gap.getMissingSkills();
            if (missing != null && !missing.isBlank())
                r.setMissingRequiredSkills(Arrays.asList(missing.split(", *")));
            r.setAiSuggestions(gap.getSuggestions());
        }
        if (result.getJob() != null) {
            r.setJobId(result.getJob().getId());
            r.setJobTitle(result.getJob().getTitle());
            r.setCompanyName(result.getJob().getCompany().getCompanyName());
        }
        r.setCreatedAt(result.getCreatedAt());
        return r;
    }

    private ResumeDto toResumeDto(Resume r) {
        ResumeDto dto = new ResumeDto();
        dto.setResumeId(r.getId());
        dto.setOriginalName(r.getOriginalName());
        dto.setUploadedAt(r.getUploadedAt());
        dto.setHasText(r.getExtractedText() != null && !r.getExtractedText().isBlank());
        return dto;
    }
}
