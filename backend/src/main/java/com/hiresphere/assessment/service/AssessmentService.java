package com.hiresphere.assessment.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hiresphere.application.entity.Application;
import com.hiresphere.application.entity.ApplicationStatus;
import com.hiresphere.application.repository.ApplicationRepository;
import com.hiresphere.assessment.dto.*;
import com.hiresphere.assessment.entity.*;
import com.hiresphere.assessment.repository.*;
import com.hiresphere.auth.repository.UserRepository;
import com.hiresphere.common.exception.BadRequestException;
import com.hiresphere.common.exception.ResourceNotFoundException;
import com.hiresphere.company.repository.CompanyProfileRepository;
import com.hiresphere.job.entity.Job;
import com.hiresphere.job.repository.JobRepository;
import com.hiresphere.student.repository.StudentProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Assessment logic (FR-TST-01 to FR-TST-07).
 */
@Service
public class AssessmentService {

    private final TestRepository testRepository;
    private final TestAttemptRepository attemptRepository;
    private final QuestionBankRepository questionBankRepository;
    private final ApplicationRepository applicationRepository;
    private final JobRepository jobRepository;
    private final CompanyProfileRepository companyProfileRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AssessmentService(TestRepository testRepository,
                              TestAttemptRepository attemptRepository,
                              QuestionBankRepository questionBankRepository,
                              ApplicationRepository applicationRepository,
                              JobRepository jobRepository,
                              CompanyProfileRepository companyProfileRepository,
                              StudentProfileRepository studentProfileRepository,
                              UserRepository userRepository) {
        this.testRepository = testRepository;
        this.attemptRepository = attemptRepository;
        this.questionBankRepository = questionBankRepository;
        this.applicationRepository = applicationRepository;
        this.jobRepository = jobRepository;
        this.companyProfileRepository = companyProfileRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.userRepository = userRepository;
    }

    /** Create a test for a job (FR-TST-01). */
    @Transactional
    public TestDto createTest(String companyEmail, CreateTestRequest req) {
        Job job = jobRepository.findById(req.getJobId())
                .orElseThrow(() -> new ResourceNotFoundException("Job not found"));

        Test test = new Test();
        test.setJob(job);
        test.setTitle(req.getTitle());
        test.setDurationMinutes(req.getDurationMinutes());

        if (req.getQuestionIds() != null && !req.getQuestionIds().isEmpty()) {
            List<QuestionBank> questions = questionBankRepository.findAllById(req.getQuestionIds());
            test.setQuestions(questions);
        }
        return toTestDto(testRepository.save(test));
    }

    /** Assign a test to an applicant — changes status to ASSESSMENT (FR-TST-02). */
    @Transactional
    public void assignTest(String companyEmail, Long testId, Long applicationId) {
        Application app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        if (app.getStatus() == ApplicationStatus.APPLIED) {
            app.setStatus(ApplicationStatus.ASSESSMENT);
            applicationRepository.save(app);
        }
    }

    /** Company: view results sorted by score (FR-TST-06). */
    public List<TestAttemptDto> getResultsForJob(String companyEmail, Long jobId) {
        List<Test> tests = testRepository.findByJobId(jobId);
        return tests.stream()
                .flatMap(t -> attemptRepository.findByTestId(t.getId()).stream()
                        .map(a -> toAttemptDto(a, t)))
                .sorted(Comparator.comparingInt(TestAttemptDto::getScore).reversed())
                .collect(Collectors.toList());
    }

    /** Student: get tests assigned to them via their applications (FR-TST-03). */
    public List<TestDto> getAssignedTests(String studentEmail) {
        var user = userRepository.findByEmail(studentEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        var student = studentProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        return applicationRepository.findByStudentId(student.getId()).stream()
                .filter(a -> a.getStatus() == ApplicationStatus.ASSESSMENT)
                .flatMap(a -> testRepository.findByJobId(a.getJob().getId()).stream())
                .filter(t -> attemptRepository.findByTestIdAndStudentId(t.getId(), student.getId()).isEmpty())
                .map(this::toTestDto)
                .collect(Collectors.toList());
    }

    /** Student submits answers — auto-evaluate MCQs (FR-TST-03, FR-TST-04). */
    @Transactional
    public TestAttemptDto submitAttempt(String studentEmail, Long testId, SubmitAttemptRequest req) {
        var user = userRepository.findByEmail(studentEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        var student = studentProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
        Test test = testRepository.findById(testId)
                .orElseThrow(() -> new ResourceNotFoundException("Test not found"));

        // One attempt per test (FR-TST-05)
        if (attemptRepository.findByTestIdAndStudentId(testId, student.getId()).isPresent())
            throw new BadRequestException("You have already submitted this test");

        // Auto-evaluate
        Map<String, String> submitted = req.getAnswers() != null ? req.getAnswers() : new HashMap<>();
        int score = 0;
        for (QuestionBank q : test.getQuestions()) {
            String submitted_ans = submitted.get(String.valueOf(q.getId()));
            if (q.getAnswer() != null && q.getAnswer().equals(submitted_ans)) score++;
        }

        TestAttempt attempt = new TestAttempt();
        attempt.setTest(test);
        attempt.setStudent(student);
        attempt.setScore(score);
        try { attempt.setAnswers(objectMapper.writeValueAsString(submitted)); } catch (Exception ignored) {}
        return toAttemptDto(attemptRepository.save(attempt), test);
    }

    /** Practice mode — browse by topic/difficulty with explanations (FR-TST-07). */
    public List<QuestionDto> getPracticeQuestions(String topic, String difficulty) {
        List<QuestionBank> qs;
        if (topic != null && difficulty != null)
            qs = questionBankRepository.findByTopicIgnoreCaseAndDifficultyIgnoreCase(topic, difficulty);
        else if (topic != null)
            qs = questionBankRepository.findByTopic(topic);
        else
            qs = questionBankRepository.findAll();
        return qs.stream().map(this::toQuestionDto).collect(Collectors.toList());
    }

    /** Admin: add question (FR-ADM-04). */
    @Transactional
    public QuestionDto addQuestion(QuestionDto dto) {
        QuestionBank q = new QuestionBank();
        q.setTopic(dto.getTopic());
        q.setCompanyTag(dto.getCompanyTag());
        q.setDifficulty(dto.getDifficulty());
        q.setQuestionText(dto.getQuestionText());
        q.setOptions(dto.getOptions());
        q.setAnswer(dto.getAnswer());
        q.setExplanation(dto.getExplanation());
        return toQuestionDto(questionBankRepository.save(q));
    }

    /** Admin: delete question (FR-ADM-04). */
    @Transactional
    public void deleteQuestion(Long id) { questionBankRepository.deleteById(id); }

    public List<QuestionDto> listQuestions() {
        return questionBankRepository.findAll().stream().map(this::toQuestionDto).collect(Collectors.toList());
    }

    // --- DTO helpers ---

    private TestDto toTestDto(Test t) {
        TestDto dto = new TestDto();
        dto.setTestId(t.getId());
        dto.setJobId(t.getJob().getId());
        dto.setJobTitle(t.getJob().getTitle());
        dto.setTitle(t.getTitle());
        dto.setDurationMinutes(t.getDurationMinutes());
        dto.setQuestions(t.getQuestions().stream().map(this::toQuestionDto).collect(Collectors.toList()));
        return dto;
    }

    private TestAttemptDto toAttemptDto(TestAttempt a, Test t) {
        TestAttemptDto dto = new TestAttemptDto();
        dto.setAttemptId(a.getId());
        dto.setTestId(t.getId());
        dto.setTestTitle(t.getTitle());
        dto.setStudentId(a.getStudent().getId());
        dto.setStudentName(a.getStudent().getFullName());
        dto.setScore(a.getScore());
        dto.setTotalQuestions(t.getQuestions().size());
        dto.setSubmittedAt(a.getSubmittedAt());
        return dto;
    }

    private QuestionDto toQuestionDto(QuestionBank q) {
        QuestionDto dto = new QuestionDto();
        dto.setQuestionId(q.getId());
        dto.setTopic(q.getTopic());
        dto.setCompanyTag(q.getCompanyTag());
        dto.setDifficulty(q.getDifficulty());
        dto.setQuestionText(q.getQuestionText());
        dto.setOptions(q.getOptions());
        dto.setAnswer(q.getAnswer());
        dto.setExplanation(q.getExplanation());
        return dto;
    }
}
