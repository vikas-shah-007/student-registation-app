package com.studentapp.controller;

import com.studentapp.dto.StudentRegistrationRequest;
import com.studentapp.dto.StudentResponse;
import com.studentapp.dto.FeeSummaryResponse;
import com.studentapp.dto.PaymentRequest;
import com.studentapp.dto.PaymentResponse;
import com.studentapp.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
/**
 * Public-facing endpoints a student uses: register for a course, and check
 * their own status by id. No update/delete power here - that's admin-only
 * (see AdminController), which is a simple form of authorization-by-API-design.
 */
@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    // POST /api/students/register
    // @Valid triggers Bean Validation on the request body against the
    // annotations in StudentRegistrationRequest (@NotBlank, @Email...).
    // A failure throws MethodArgumentNotValidException, handled globally.
    @PostMapping("/register")
    public ResponseEntity<StudentResponse> register(@Valid @RequestBody StudentRegistrationRequest request) {
        StudentResponse response = studentService.registerStudent(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED); // 201 Created
    }

    // GET /api/students/{id} -> a student checking their own registration/fee status
    @GetMapping("/{id}")
    public ResponseEntity<StudentResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.getStudentById(id));
    }

    @GetMapping("/{id}/fees")
    public ResponseEntity<FeeSummaryResponse> getFeeDetails(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.getFeeDetails(id));
    }

    @GetMapping("/{id}/payments")
    public List<PaymentResponse> getPaymentHistory(@PathVariable Long id) {
        return studentService.getPaymentHistory(id);
    }

    @PostMapping("/{id}/payments")
    public ResponseEntity<PaymentResponse> addPayment(@PathVariable Long id,
                                                       @Valid @RequestBody PaymentRequest request) {
        return new ResponseEntity<>(studentService.addPayment(id, request), HttpStatus.CREATED);
    }
}
