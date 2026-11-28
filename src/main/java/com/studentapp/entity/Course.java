package com.studentapp.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * JPA Entity -> mapped directly to the "courses" table in PostgreSQL.
 * Every field below becomes a column (Hibernate uses reflection to read/write them).
 */
@Entity
@Table(name = "courses")
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // maps to Postgres SERIAL / IDENTITY column
    private Long id;

    @Column(name = "code", unique = true, nullable = false, length = 20)
    private String code; // e.g. "CS101"

    @Column(name = "name", nullable = false, length = 100)
    private String name; // e.g. "Computer Science Fundamentals"

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "fees", nullable = false)
    private BigDecimal fees;

    @Column(name = "duration_months")
    private Integer durationMonths;

    // ---- Constructors ----

    public Course() {
        // JPA requires a no-arg constructor to instantiate entities via reflection
    }

    public Course(String code, String name, String description, BigDecimal fees, Integer durationMonths) {
        this.code = code;
        this.name = name;
        this.description = description;
        this.fees = fees;
        this.durationMonths = durationMonths;
    }

    // ---- Getters & Setters ----

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getFees() { return fees; }
    public void setFees(BigDecimal fees) { this.fees = fees; }

    public Integer getDurationMonths() { return durationMonths; }
    public void setDurationMonths(Integer durationMonths) { this.durationMonths = durationMonths; }
}
