package com.studentapp.controller;

import com.studentapp.dto.StatsResponse;
import com.studentapp.dto.StudentResponse;
import com.studentapp.dto.StudentUpdateRequest;
import com.studentapp.entity.FeeStatus;
import com.studentapp.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Admin-only endpoints: view every student, edit their details, flip their
 * fee-paid status, and view aggregate stats.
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

    // GET /api/admin/students/paid  and  /api/admin/students/unpaid
    @GetMapping("/students/paid")
    public List<StudentResponse> getPaidStudents() {
        return studentService.getStudentsByFeeStatus(FeeStatus.PAID);
    }

    @GetMapping("/students/unpaid")
    public List<StudentResponse> getUnpaidStudents() {
        return studentService.getStudentsByFeeStatus(FeeStatus.UNPAID);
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
        String statusValue = body.get("status");
        if (statusValue == null) {
            throw new IllegalArgumentException("Request body must contain a 'status' field: PAID or UNPAID");
        }
        // FeeStatus.valueOf throws IllegalArgumentException for an unknown string,
        // which GlobalExceptionHandler turns into a clean 400 response.
        FeeStatus newStatus = FeeStatus.valueOf(statusValue.toUpperCase());
        return ResponseEntity.ok(studentService.updateFeeStatus(id, newStatus));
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
