package com.studentapp.service;

import com.studentapp.dto.StatsResponse;
import com.studentapp.dto.StudentRegistrationRequest;
import com.studentapp.dto.StudentResponse;
import com.studentapp.dto.StudentUpdateRequest;
import com.studentapp.entity.FeeStatus;

import java.util.List;

public interface StudentService {
    StudentResponse registerStudent(StudentRegistrationRequest request);
    StudentResponse getStudentById(Long id);
    List<StudentResponse> getAllStudents();
    List<StudentResponse> getStudentsByFeeStatus(FeeStatus feeStatus);
    StudentResponse updateStudent(Long id, StudentUpdateRequest request);
    StudentResponse updateFeeStatus(Long id, FeeStatus newStatus);
    void deleteStudent(Long id);
    StatsResponse getStats();
}
