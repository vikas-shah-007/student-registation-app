package com.studentapp.dto;

import com.studentapp.entity.FeeStatus;
import com.studentapp.entity.Student;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class FeeSummaryResponse {

    private Long studentId;
    private BigDecimal totalFees;
    private BigDecimal totalPaid;
    private BigDecimal pendingAmount;
    private BigDecimal remainingBalance;
    private BigDecimal paymentPercentage;
    private FeeStatus paymentStatus;

    public static FeeSummaryResponse fromStudent(Student student, BigDecimal totalPaid, BigDecimal pendingAmount) {
        FeeSummaryResponse response = new FeeSummaryResponse();
        BigDecimal fees = student.getTotalFees();
        response.studentId = student.getId();
        response.totalFees = fees;
        response.totalPaid = totalPaid;
        response.pendingAmount = pendingAmount;
        response.remainingBalance = fees.subtract(totalPaid);
        response.paymentPercentage = fees.signum() <= 0
                ? BigDecimal.ZERO.setScale(2)
                : totalPaid.multiply(BigDecimal.valueOf(100)).divide(fees, 2, RoundingMode.HALF_UP);
        response.paymentStatus = StudentResponse.calculateFeeStatus(totalPaid, fees);
        return response;
    }

    public Long getStudentId() { return studentId; }
    public BigDecimal getTotalFees() { return totalFees; }
    public BigDecimal getTotalPaid() { return totalPaid; }
    public BigDecimal getPendingAmount() { return pendingAmount; }
    public BigDecimal getRemainingBalance() { return remainingBalance; }
    public BigDecimal getPaymentPercentage() { return paymentPercentage; }
    public FeeStatus getPaymentStatus() { return paymentStatus; }
}
