package com.hiresphere.common.exception;

/**
 * Thrown when too many failed login attempts have been recorded
 * (NFR-SEC-09: after 5 failed attempts per email or IP within 15 minutes,
 * further attempts are blocked for 15 minutes).
 * Maps to HTTP 429.
 */
public class RateLimitExceededException extends RuntimeException {
    public RateLimitExceededException(String message) {
        super(message);
    }
}
