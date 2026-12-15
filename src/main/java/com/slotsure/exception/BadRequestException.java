package com.slotsure.exception;

import java.util.Collections;
import java.util.Map;

/**
 * Thrown when a client submits an invalid request or missing role-specific fields.
 */
public class BadRequestException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public BadRequestException(String message) {
        super(message);
        this.fieldErrors = Collections.emptyMap();
    }

    public BadRequestException(String message, Map<String, String> fieldErrors) {
        super(message);
        this.fieldErrors = fieldErrors != null ? fieldErrors : Collections.emptyMap();
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
