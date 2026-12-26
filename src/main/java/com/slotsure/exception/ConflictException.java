package com.slotsure.exception;

/**
 * Thrown when a requested state change conflicts with existing records (e.g. overlapping availability).
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
