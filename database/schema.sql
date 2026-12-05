-- ============================================================================
-- Student Registration App - PostgreSQL schema
--
-- HOW TO USE:
--   1. Create the database first (run this line alone in psql / pgAdmin,
--      it cannot run inside the same transaction as the CREATE TABLE below):
--         CREATE DATABASE student_registration_db;
--   2. Connect to that database ( \c student_registration_db  in psql,
--      or select it in pgAdmin's dropdown ).
--   3. Run the rest of this file to create the tables and seed sample courses.
--
-- NOTE: If you'd rather let Hibernate create the tables for you automatically,
-- you don't need to run this file at all - just create the empty database in
-- step 1, keep spring.jpa.hibernate.ddl-auto=update in application.properties,
-- and start the Spring Boot app. This file is provided so you can inspect /
-- version-control the schema explicitly, or run it if ddl-auto=validate.
-- ============================================================================

-- Drop tables if re-running this script during development (children first!)
DROP TABLE IF EXISTS payments;
DROP TABLE IF EXISTS students;
DROP TABLE IF EXISTS courses;

-- ----------------------------------------------------------------------------
-- COURSES
-- ----------------------------------------------------------------------------
CREATE TABLE courses (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(20)  NOT NULL UNIQUE,
    name            VARCHAR(100) NOT NULL,
    description     VARCHAR(500),
    fees            NUMERIC(10, 2) NOT NULL,
    duration_months INTEGER
);

-- ----------------------------------------------------------------------------
-- STUDENTS
-- ----------------------------------------------------------------------------
CREATE TABLE students (
    id             BIGSERIAL PRIMARY KEY,
    name           VARCHAR(100) NOT NULL,
    email          VARCHAR(150) NOT NULL UNIQUE,
    phone          VARCHAR(20),
    course_id      BIGINT NOT NULL REFERENCES courses(id) ON DELETE RESTRICT,
    total_fees     NUMERIC(10, 2) NOT NULL,
    fee_status     VARCHAR(20) NOT NULL DEFAULT 'UNPAID'
                       CHECK (fee_status IN ('PAID', 'UNPAID', 'PARTIALLY_PAID')),
    registered_at  TIMESTAMP NOT NULL DEFAULT NOW()
);

-- ----------------------------------------------------------------------------
-- PAYMENT LEDGER
-- ----------------------------------------------------------------------------
CREATE TABLE payments (
    id              BIGSERIAL PRIMARY KEY,
    student_id      BIGINT NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    amount          NUMERIC(10, 2) NOT NULL CHECK (amount > 0),
    payment_date    DATE NOT NULL,
    status          VARCHAR(10) NOT NULL DEFAULT 'PENDING'
                        CHECK (status IN ('PENDING', 'VERIFIED', 'REJECTED')),
    idempotency_key VARCHAR(100) NOT NULL UNIQUE,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    reviewed_at     TIMESTAMP
);

-- Helpful indexes for the lookups the app performs most often
CREATE INDEX idx_students_fee_status ON students(fee_status);
CREATE INDEX idx_students_course_id  ON students(course_id);
CREATE INDEX idx_payments_student_status ON payments(student_id, status);

-- ----------------------------------------------------------------------------
-- SEED DATA - a handful of default courses (matches StartupDataLoader.java,
-- so it's safe whether Hibernate or this script inserts them first)
-- ----------------------------------------------------------------------------
INSERT INTO courses (code, name, description, fees, duration_months) VALUES
    ('CS101',   'Computer Science Fundamentals', 'Intro to programming, data structures & algorithms', 15000.00, 6),
    ('MATH201', 'Applied Mathematics',           'Calculus, linear algebra and statistics',            10000.00, 4),
    ('BUS301',  'Business Administration',       'Management, finance and marketing basics',           18000.00, 8),
    ('DES101',  'UI/UX Design',                  'Design principles, Figma, and prototyping',           12000.00, 3);

-- Example of a sample student row (optional, comment out if not needed)
-- INSERT INTO students (name, email, phone, course_id, fee_status)
-- VALUES ('Test Student', 'test.student@example.com', '9999999999',
--         (SELECT id FROM courses WHERE code = 'CS101'), 'UNPAID');
