package com.studentapp.dto;

import jakarta.validation.constraints.Email;

/**
 * DTO used by the ADMIN to update an existing student's details.
 * All fields are optional (nullable) - the service layer only updates the
 * fields that were actually provided, leaving the rest untouched.
 */
public class StudentUpdateRequest {

    private String name;

    @Email(message = "Email must be valid")
    private String email;

    private String phone;

    private String courseCode; // allow admin to move student to a different course

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getCourseCode() { return courseCode; }
    public void setCourseCode(String courseCode) { this.courseCode = courseCode; }
}
