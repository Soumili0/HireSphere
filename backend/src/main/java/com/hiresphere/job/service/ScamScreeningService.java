package com.hiresphere.job.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

/**
 * Scans job text for scam indicators (FR-JOB-10, SRS Section 8.6).
 *
 * <p>The keyword list is configurable via {@code app.company.scam-keywords}.
 * A flag never removes a job by itself; an administrator decides (BR-13).
 */
@Service
public class ScamScreeningService {

    private final List<String> scamKeywords;

    public ScamScreeningService(
            @Value("${app.company.scam-keywords:registration fee,security deposit,pay to apply," +
                   "training fee,refundable deposit,guaranteed job,100% placement}") String keywords) {
        this.scamKeywords = Arrays.stream(keywords.split(","))
                .map(String::trim)
                .map(String::toLowerCase)
                .toList();
    }

    /**
     * Returns {@code true} if the text contains one or more scam indicators.
     *
     * @param text job title + description combined
     */
    public boolean containsScamIndicators(String text) {
        if (text == null) return false;
        String lower = text.toLowerCase();
        return scamKeywords.stream().anyMatch(lower::contains);
    }

    /**
     * Returns the first matched keyword for audit / logging.
     */
    public String firstMatchedKeyword(String text) {
        if (text == null) return null;
        String lower = text.toLowerCase();
        return scamKeywords.stream().filter(lower::contains).findFirst().orElse(null);
    }
}
