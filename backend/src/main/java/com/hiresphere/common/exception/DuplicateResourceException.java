package com.hiresphere.common.exception;

/**
 * Thrown when a resource with a unique constraint already exists
 * (for example, a duplicate email registration — FR-AUTH-06).
 * Maps to HTTP 409.
 */
public class DuplicateResourceException extends RuntimeException {
    public DuplicateResourceException(String message) {
        super(message);
    }
}
