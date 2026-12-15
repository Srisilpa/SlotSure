package com.slotsure.exception;

/**
 * Thrown when a requested entity (such as a doctor application) does not exist.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
