package com.slotsure.exception;

/**
 * Thrown when login fails due to an unknown email or incorrect password.
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException(String message) {
        super(message);
    }
}
