package com.hiresphere.cv.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Result of one CV analysis run (FR-CV-05 to FR-CV-12).
 *
 * <p>ATS result, match % and eligibility are always three separate fields (BR-06).
 * Every response includes the disclaimer required by FR-CV-12.
 */
public class CvAnalysisResponse {

    private Long matchResultId;
    private int matchPercent;
    private int atsScore;
    private boolean eligible;
    private String eligibilityNote;

    private List<String> matchedRequiredSkills;
    private List<String> missingRequiredSkills;
    private List<String> matchedPreferredSkills;

    /** AI-generated suggestions — null until async call completes (FR-CV-09). */
    private String aiSuggestions;

    /** Set to true while AI suggestions are still loading (FR-CV-09). */
    private boolean aiPending;

    /** Job reference (null for pasted JD). */
    private Long jobId;
    private String jobTitle;
    private String companyName;

    // FR-CV-12 — always present
    private String disclaimer;

    private LocalDateTime createdAt;

    public void setDisclaimerText() {
        this.disclaimer = "Results are indicative and do not guarantee any ATS result, eligibility or selection. (FR-CV-12)";
    }

    // getters / setters

    public Long getMatchResultId() { return matchResultId; }
    public void setMatchResultId(Long matchResultId) { this.matchResultId = matchResultId; }

    public int getMatchPercent() { return matchPercent; }
    public void setMatchPercent(int matchPercent) { this.matchPercent = matchPercent; }

    public int getAtsScore() { return atsScore; }
    public void setAtsScore(int atsScore) { this.atsScore = atsScore; }

    public boolean isEligible() { return eligible; }
    public void setEligible(boolean eligible) { this.eligible = eligible; }

    public String getEligibilityNote() { return eligibilityNote; }
    public void setEligibilityNote(String eligibilityNote) { this.eligibilityNote = eligibilityNote; }

    public List<String> getMatchedRequiredSkills() { return matchedRequiredSkills; }
    public void setMatchedRequiredSkills(List<String> matchedRequiredSkills) { this.matchedRequiredSkills = matchedRequiredSkills; }

    public List<String> getMissingRequiredSkills() { return missingRequiredSkills; }
    public void setMissingRequiredSkills(List<String> missingRequiredSkills) { this.missingRequiredSkills = missingRequiredSkills; }

    public List<String> getMatchedPreferredSkills() { return matchedPreferredSkills; }
    public void setMatchedPreferredSkills(List<String> matchedPreferredSkills) { this.matchedPreferredSkills = matchedPreferredSkills; }

    public String getAiSuggestions() { return aiSuggestions; }
    public void setAiSuggestions(String aiSuggestions) { this.aiSuggestions = aiSuggestions; }

    public boolean isAiPending() { return aiPending; }
    public void setAiPending(boolean aiPending) { this.aiPending = aiPending; }

    public Long getJobId() { return jobId; }
    public void setJobId(Long jobId) { this.jobId = jobId; }

    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getDisclaimer() { return disclaimer; }
    public void setDisclaimer(String disclaimer) { this.disclaimer = disclaimer; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
