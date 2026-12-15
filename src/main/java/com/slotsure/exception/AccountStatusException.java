package com.slotsure.exception;

/**
 * Thrown when an authenticated account is disabled or awaiting/denied approval.
 */
public class AccountStatusException extends RuntimeException {

    public AccountStatusException(String message) {
        super(message);
    }
}
