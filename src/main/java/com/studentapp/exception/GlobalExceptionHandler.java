package com.studentapp.exception;

import com.studentapp.dto.ErrorResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

/**
 * CENTRALISED EXCEPTION HANDLING.
 *
 * @RestControllerAdvice makes this class intercept exceptions thrown from ANY
 * @RestController in the app. Instead of wrapping every controller method in
 * try/catch, we throw meaningful exceptions from the service layer and let
 * Spring route them here, where we translate them into clean HTTP responses.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 404 - entity not found
    @ExceptionHandler({StudentNotFoundException.class, CourseNotFoundException.class, PaymentNotFoundException.class})
    public ResponseEntity<ErrorResponse> handleNotFound(RuntimeException ex) {
        ErrorResponse body = new ErrorResponse(HttpStatus.NOT_FOUND.value(), ex.getMessage());
        return new ResponseEntity<>(body, HttpStatus.NOT_FOUND);
    }

    // 409 - conflict, e.g. duplicate email
    @ExceptionHandler({DuplicateEmailException.class, PaymentConflictException.class, DataIntegrityViolationException.class})
    public ResponseEntity<ErrorResponse> handleConflict(RuntimeException ex) {
        String message = ex instanceof DataIntegrityViolationException
                ? "The request conflicts with existing data"
                : ex.getMessage();
        ErrorResponse body = new ErrorResponse(HttpStatus.CONFLICT.value(), message);
        return new ResponseEntity<>(body, HttpStatus.CONFLICT);
    }

    // 400 - @Valid annotation failures on request DTOs (e.g. blank name, bad email)
    // We build a HashMap<fieldName, errorMessage> so the frontend can highlight
    // exactly which form field failed.
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new HashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(error.getField(), error.getDefaultMessage());
        }
        return new ResponseEntity<>(fieldErrors, HttpStatus.BAD_REQUEST);
    }

    // 400 - illegal arguments/state raised manually in the service layer
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {
        ErrorResponse body = new ErrorResponse(HttpStatus.BAD_REQUEST.value(), ex.getMessage());
        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }

    // 500 - catch-all safety net for anything unexpected (DB down, NPE, etc.)
    // Prevents raw stack traces from leaking to the client.
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {
        ErrorResponse body = new ErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Something went wrong: " + ex.getMessage()
        );
        return new ResponseEntity<>(body, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
