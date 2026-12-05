package com.studentapp.repository;

import com.studentapp.entity.Payment;
import com.studentapp.entity.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @Query("select sum(p.amount) from Payment p where p.student.id = :studentId and p.status = :status")
    BigDecimal sumAmountByStudentAndStatus(@Param("studentId") Long studentId,
                                          @Param("status") PaymentStatus status);

    boolean existsByIdempotencyKey(String idempotencyKey);

    List<Payment> findByStudentIdOrderByPaymentDateDescIdDesc(Long studentId);

    Optional<Payment> findByIdAndStudentId(Long paymentId, Long studentId);
}
