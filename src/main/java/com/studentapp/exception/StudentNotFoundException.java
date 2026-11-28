package com.studentapp.exception;

/**
 * Custom checked-by-design runtime exception thrown when a student id lookup fails.
 * Extending RuntimeException means callers aren't forced to catch it everywhere -
 * it bubbles up to GlobalExceptionHandler which turns it into a 404 response.
 */
public class StudentNotFoundException extends RuntimeException {
    public StudentNotFoundException(Long id) {
        super("Student not found with id: " + id);
    }
}
