package com.studentapp.dto;

import com.studentapp.entity.FeeStatus;
import com.studentapp.entity.Student;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO returned to the client (student or admin UI) after mapping from the
 * Student + Course entities. Flattening the course name/fees in here means
 * the frontend gets everything it needs in one object without extra calls.
 */
public class StudentResponse {

    private Long id;
    private String name;
    private String email;
    private String phone;
    private String courseCode;
    private String courseName;
    private BigDecimal totalFees;
    private BigDecimal totalPaid;
    private BigDecimal pendingAmount;
    private BigDecimal remainingBalance;
    private BigDecimal paymentPercentage;
    private FeeStatus feeStatus;
    private LocalDateTime registeredAt;

    public StudentResponse() {}

    /**
     * Static factory method: converts an Entity -> DTO in one place so every
     * controller/service that needs this mapping calls the same logic
     * (keeps mapping consistent and easy to change later).
     */
    public static StudentResponse fromEntity(Student student, BigDecimal totalPaid, BigDecimal pendingAmount) {
        StudentResponse dto = new StudentResponse();
        dto.setId(student.getId());
        dto.setName(student.getName());
        dto.setEmail(student.getEmail());
        dto.setPhone(student.getPhone());
        dto.setCourseCode(student.getCourse().getCode());
        dto.setCourseName(student.getCourse().getName());
        FeeSummaryResponse summary = FeeSummaryResponse.fromStudent(student, totalPaid, pendingAmount);
        dto.setTotalFees(summary.getTotalFees());
        dto.setTotalPaid(totalPaid);
        dto.setPendingAmount(pendingAmount);
        dto.setRemainingBalance(summary.getRemainingBalance());
        dto.setPaymentPercentage(summary.getPaymentPercentage());
        dto.setFeeStatus(summary.getPaymentStatus());
        dto.setRegisteredAt(student.getRegisteredAt());
        return dto;
    }

    public static FeeStatus calculateFeeStatus(BigDecimal totalPaid, BigDecimal totalFees) {
        if (totalPaid.signum() == 0) {
            return FeeStatus.UNPAID;
        }
        return totalPaid.compareTo(totalFees) >= 0 ? FeeStatus.PAID : FeeStatus.PARTIALLY_PAID;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getCourseCode() { return courseCode; }
    public void setCourseCode(String courseCode) { this.courseCode = courseCode; }

    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }

    public BigDecimal getTotalFees() { return totalFees; }
    public void setTotalFees(BigDecimal totalFees) { this.totalFees = totalFees; }

    public BigDecimal getTotalPaid() { return totalPaid; }
    public void setTotalPaid(BigDecimal totalPaid) { this.totalPaid = totalPaid; }

    public BigDecimal getPendingAmount() { return pendingAmount; }
    public void setPendingAmount(BigDecimal pendingAmount) { this.pendingAmount = pendingAmount; }

    public BigDecimal getRemainingBalance() { return remainingBalance; }
    public void setRemainingBalance(BigDecimal remainingBalance) { this.remainingBalance = remainingBalance; }

    public BigDecimal getPaymentPercentage() { return paymentPercentage; }
    public void setPaymentPercentage(BigDecimal paymentPercentage) { this.paymentPercentage = paymentPercentage; }

    public FeeStatus getFeeStatus() { return feeStatus; }
    public void setFeeStatus(FeeStatus feeStatus) { this.feeStatus = feeStatus; }

    public LocalDateTime getRegisteredAt() { return registeredAt; }
    public void setRegisteredAt(LocalDateTime registeredAt) { this.registeredAt = registeredAt; }
}
