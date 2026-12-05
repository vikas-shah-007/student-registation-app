package com.studentapp.controller;

import com.studentapp.dto.StatsResponse;
import com.studentapp.dto.FeeSummaryResponse;
import com.studentapp.dto.PaymentRequest;
import com.studentapp.dto.PaymentResponse;
import com.studentapp.dto.StudentResponse;
import com.studentapp.dto.StudentUpdateRequest;
import com.studentapp.entity.FeeStatus;
import com.studentapp.entity.PaymentStatus;
import com.studentapp.exception.PaymentConflictException;
import com.studentapp.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Admin-facing endpoints: view students, manage their details, review
 * payments, and view aggregate stats.
 *
 * (In a production app you'd add Spring Security here so only an
 * authenticated admin user can hit these routes - omitted for this demo to
 * keep focus on the core Spring/JPA/collections concepts requested.)
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final StudentService studentService;

    public AdminController(StudentService studentService) {
        this.studentService = studentService;
    }

    // GET /api/admin/students -> full roster
    @GetMapping("/students")
    public List<StudentResponse> getAllStudents() {
        return studentService.getAllStudents();
    }

    // GET /api/admin/students/{id}
    @GetMapping("/students/{id}")
    public ResponseEntity<StudentResponse> getStudent(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.getStudentById(id));
    }

    @GetMapping("/students/{id}/fees")
    public ResponseEntity<FeeSummaryResponse> getStudentFees(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.getFeeDetails(id));
    }

    @GetMapping("/students/{id}/payments")
    public List<PaymentResponse> getStudentPayments(@PathVariable Long id) {
        return studentService.getPaymentHistory(id);
    }

    @PostMapping("/students/{id}/payments")
    public ResponseEntity<PaymentResponse> addStudentPayment(@PathVariable Long id,
                                                              @Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(studentService.addPayment(id, request));
    }

    // GET /api/admin/students/paid  and  /api/admin/students/unpaid
    @GetMapping("/students/paid")
    public List<StudentResponse> getPaidStudents() {
        return studentService.getStudentsByFeeStatus(FeeStatus.PAID);
    }

    @GetMapping("/students/unpaid")
    public List<StudentResponse> getUnpaidStudents() {
        return studentService.getStudentsByFeeStatus(FeeStatus.UNPAID);
    }

    @GetMapping("/students/partially-paid")
    public List<StudentResponse> getPartiallyPaidStudents() {
        return studentService.getStudentsByFeeStatus(FeeStatus.PARTIALLY_PAID);
    }

    // PUT /api/admin/students/{id} -> edit name/email/phone/course
    @PutMapping("/students/{id}")
    public ResponseEntity<StudentResponse> updateStudent(@PathVariable Long id,
                                                           @Valid @RequestBody StudentUpdateRequest request) {
        return ResponseEntity.ok(studentService.updateStudent(id, request));
    }

    // PATCH /api/admin/students/{id}/fee-status  Body: { "status": "PAID" }
    // PATCH (not PUT) because we're only changing one field, not replacing the whole resource.
    @PatchMapping("/students/{id}/fee-status")
    public ResponseEntity<StudentResponse> updateFeeStatus(@PathVariable Long id,
                                                             @RequestBody Map<String, String> body) {
        throw new PaymentConflictException(
                "Fee status is calculated from verified payments. Review a payment instead.");
    }

    @PatchMapping("/payments/{paymentId}/verify")
    public ResponseEntity<PaymentResponse> verifyPayment(@PathVariable Long paymentId) {
        return ResponseEntity.ok(studentService.reviewPayment(paymentId, PaymentStatus.VERIFIED));
    }

    @PatchMapping("/payments/{paymentId}/reject")
    public ResponseEntity<PaymentResponse> rejectPayment(@PathVariable Long paymentId) {
        return ResponseEntity.ok(studentService.reviewPayment(paymentId, PaymentStatus.REJECTED));
    }

    // DELETE /api/admin/students/{id}
    @DeleteMapping("/students/{id}")
    public ResponseEntity<Void> deleteStudent(@PathVariable Long id) {
        studentService.deleteStudent(id);
        return ResponseEntity.noContent().build(); // 204
    }

    // GET /api/admin/stats -> dashboard summary card
    @GetMapping("/stats")
    public StatsResponse getStats() {
        return studentService.getStats();
    }
}
