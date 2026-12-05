package com.studentapp.dto;

import com.studentapp.entity.Payment;
import com.studentapp.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class PaymentResponse {

    private Long id;
    private Long studentId;
    private BigDecimal amount;
    private LocalDate paymentDate;
    private PaymentStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime reviewedAt;

    public static PaymentResponse fromEntity(Payment payment) {
        PaymentResponse response = new PaymentResponse();
        response.id = payment.getId();
        response.studentId = payment.getStudent().getId();
        response.amount = payment.getAmount();
        response.paymentDate = payment.getPaymentDate();
        response.status = payment.getStatus();
        response.createdAt = payment.getCreatedAt();
        response.reviewedAt = payment.getReviewedAt();
        return response;
    }

    public Long getId() { return id; }
    public Long getStudentId() { return studentId; }
    public BigDecimal getAmount() { return amount; }
    public LocalDate getPaymentDate() { return paymentDate; }
    public PaymentStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
}
