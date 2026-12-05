package com.studentapp.service;

import com.studentapp.dto.StatsResponse;
import com.studentapp.dto.StudentRegistrationRequest;
import com.studentapp.dto.StudentResponse;
import com.studentapp.dto.StudentUpdateRequest;
import com.studentapp.dto.PaymentRequest;
import com.studentapp.dto.PaymentResponse;
import com.studentapp.entity.PaymentStatus;
import com.studentapp.dto.FeeSummaryResponse;
import com.studentapp.entity.FeeStatus;

import java.util.List;

public interface StudentService {
    StudentResponse registerStudent(StudentRegistrationRequest request);
    StudentResponse getStudentById(Long id);
    List<StudentResponse> getAllStudents();
    List<StudentResponse> getStudentsByFeeStatus(FeeStatus feeStatus);
    StudentResponse updateStudent(Long id, StudentUpdateRequest request);
    void deleteStudent(Long id);
    StatsResponse getStats();
    FeeSummaryResponse getFeeDetails(Long studentId);
    List<PaymentResponse> getPaymentHistory(Long studentId);
    PaymentResponse addPayment(Long studentId, PaymentRequest request);
    PaymentResponse reviewPayment(Long paymentId, PaymentStatus status);
}
