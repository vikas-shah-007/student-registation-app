-- Run once against an existing student_registration_db before starting the
-- upgraded application. This migration keeps existing student rows intact.
BEGIN;

ALTER TABLE students ADD COLUMN IF NOT EXISTS total_fees NUMERIC(10, 2);

UPDATE students s
SET total_fees = c.fees
FROM courses c
WHERE s.course_id = c.id
  AND s.total_fees IS NULL;

ALTER TABLE students ALTER COLUMN total_fees SET NOT NULL;
ALTER TABLE students ALTER COLUMN fee_status TYPE VARCHAR(20);
ALTER TABLE students DROP CONSTRAINT IF EXISTS students_fee_status_check;
ALTER TABLE students ADD CONSTRAINT students_fee_status_check
    CHECK (fee_status IN ('PAID', 'UNPAID', 'PARTIALLY_PAID'));

CREATE TABLE IF NOT EXISTS payments (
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

CREATE INDEX IF NOT EXISTS idx_payments_student_status ON payments(student_id, status);

-- Existing manually-paid students have no payment ledger entries. Create one
-- verified legacy entry for each so existing paid balances remain accurate.
INSERT INTO payments (student_id, amount, payment_date, status, idempotency_key)
SELECT s.id, s.total_fees, s.registered_at::date, 'VERIFIED', 'legacy-paid-' || s.id
FROM students s
WHERE s.fee_status = 'PAID'
  AND NOT EXISTS (
      SELECT 1 FROM payments p WHERE p.idempotency_key = 'legacy-paid-' || s.id
  );

COMMIT;
