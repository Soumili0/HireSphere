package com.hiresphere.assessment.entity;

import jakarta.persistence.*;

/**
 * MCQ question in the question bank, managed by admin (FR-ADM-04, FR-TST-07).
 */
@Entity
@Table(name = "question_bank")
public class QuestionBank {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "question_id")
    private Long id;

    private String topic;

    @Column(name = "company_tag")
    private String companyTag;

    private String difficulty; // EASY | MEDIUM | HARD

    @Column(name = "question_text", nullable = false, columnDefinition = "TEXT")
    private String questionText;

    /** JSON array of option strings, e.g. ["A","B","C","D"]. */
    @Column(columnDefinition = "TEXT")
    private String options;

    @Column(nullable = false)
    private String answer; // correct option

    @Column(columnDefinition = "TEXT")
    private String explanation;

    // getters / setters

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public String getCompanyTag() { return companyTag; }
    public void setCompanyTag(String companyTag) { this.companyTag = companyTag; }
    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public String getQuestionText() { return questionText; }
    public void setQuestionText(String questionText) { this.questionText = questionText; }
    public String getOptions() { return options; }
    public void setOptions(String options) { this.options = options; }
    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
}
