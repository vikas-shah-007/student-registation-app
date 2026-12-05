package com.studentapp.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;

import java.math.BigDecimal;

/**
 * DTO (Data Transfer Object) used as the REQUEST BODY when a student registers.
 * We never expose the JPA @Entity directly to the outside world - DTOs keep the
 * public API contract separate from the database model, and let us validate
 * incoming JSON with Bean Validation annotations before it ever touches the DB.
 */
public class StudentRegistrationRequest {

    @NotBlank(message = "Name is required")
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;

    @NotBlank(message = "Phone number is required")
    private String phone;

    @NotBlank(message = "Course code is required")
    private String courseCode; // student picks a course by its code, e.g. "CS101"

    @DecimalMin(value = "0.00", message = "Initial payment cannot be negative")
    @Digits(integer = 8, fraction = 2, message = "Initial payment must have at most 2 decimal places")
    private BigDecimal initialPaymentAmount = BigDecimal.ZERO;

    public StudentRegistrationRequest() {}

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getCourseCode() { return courseCode; }
    public void setCourseCode(String courseCode) { this.courseCode = courseCode; }

    public BigDecimal getInitialPaymentAmount() { return initialPaymentAmount; }
    public void setInitialPaymentAmount(BigDecimal initialPaymentAmount) { this.initialPaymentAmount = initialPaymentAmount; }
}
