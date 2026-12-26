package com.hiresphere.common.exception;

/**
 * Thrown when a request contains invalid data that cannot be processed.
 * Maps to HTTP 400.
 */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
