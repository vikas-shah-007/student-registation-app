package com.studentapp.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * JPA Entity -> mapped to the "students" table.
 * Each Student is linked to one Course via a Many-to-One relationship
 * (many students can be enrolled in one course).
 */
@Entity
@Table(name = "students")
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "email", nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "phone", length = 20)
    private String phone;

    // Many students -> one course. FetchType.LAZY means the course row is only
    // pulled from the DB when .getCourse() is actually called, not automatically
    // every time a student is loaded (keeps queries cheap).
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(name = "total_fees", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalFees;

    @Enumerated(EnumType.STRING)
    @Column(name = "fee_status", nullable = false, length = 20)
    private FeeStatus feeStatus = FeeStatus.UNPAID;

    @OneToMany(mappedBy = "student", cascade = CascadeType.REMOVE)
    private List<Payment> payments = new ArrayList<>();

    @Column(name = "registered_at", nullable = false, updatable = false)
    private LocalDateTime registeredAt;

    public Student() {
    }

    public Student(String name, String email, String phone, Course course) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.course = course;
        this.totalFees = course.getFees();
        this.feeStatus = FeeStatus.UNPAID;
    }

    /**
     * Lifecycle callback: JPA calls this automatically right before the entity
     * is first INSERTed, so we never forget to stamp the registration time.
     */
    @PrePersist
    protected void onCreate() {
        this.registeredAt = LocalDateTime.now();
    }

    // ---- Getters & Setters ----

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public Course getCourse() { return course; }
    public void setCourse(Course course) { this.course = course; }

    public BigDecimal getTotalFees() { return totalFees; }
    public void setTotalFees(BigDecimal totalFees) { this.totalFees = totalFees; }

    public FeeStatus getFeeStatus() { return feeStatus; }
    public void setFeeStatus(FeeStatus feeStatus) { this.feeStatus = feeStatus; }

    public List<Payment> getPayments() { return payments; }

    public LocalDateTime getRegisteredAt() { return registeredAt; }
    public void setRegisteredAt(LocalDateTime registeredAt) { this.registeredAt = registeredAt; }
}
