package com.studentapp.repository;

import com.studentapp.entity.FeeStatus;
import com.studentapp.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByEmail(String email);

    boolean existsByEmail(String email);

    // Auto-generated query: SELECT * FROM students WHERE fee_status = ?
    List<Student> findByFeeStatus(FeeStatus feeStatus);

    long countByFeeStatus(FeeStatus feeStatus);
}
