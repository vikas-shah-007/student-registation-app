package com.studentapp.exception;

/**
 * Thrown when a student tries to register with an email that's already taken.
 */
public class DuplicateEmailException extends RuntimeException {
    public DuplicateEmailException(String email) {
        super("A student with email '" + email + "' is already registered");
    }
}
