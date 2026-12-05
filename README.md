# Student Registration App (Spring Boot + PostgreSQL)

A small full-stack demo: students register for a course, admins manage students
and track fee payments. Built to showcase core Spring Boot + Java concepts with
comments explaining what each piece does.

## Concepts demonstrated
- **Dependency Injection** — constructor injection everywhere (controllers ← services ← repositories/cache)
- **Layered architecture** — Controller → Service (interface + impl) → Repository → PostgreSQL
- **Spring Data JPA** — auto-generated queries, `@Entity`/`@ManyToOne` mapping
- **HashMap** — `InMemoryCacheManager.courseCatalog`, warmed once at startup (`StartupDataLoader`)
- **ConcurrentHashMap** — `InMemoryCacheManager.studentLookupCache`, safely mutated by concurrent HTTP requests
- **AtomicLong** — thread-safe paid/unpaid counters
- **Enums** — `FeeStatus` (`PAID` / `PARTIALLY_PAID` / `UNPAID`) and payment review status
- **Custom exceptions + `@RestControllerAdvice`** — centralised, uniform error handling
- **Bean Validation** — `@NotBlank`, `@Email` on request DTOs
- **`Optional`, Streams, lambdas** — used throughout the service layer
- **`@Transactional`** — atomic DB writes
- **DTOs** — entities never leak straight to the API

## Project layout
```
src/main/java/com/studentapp/
  ├─ StudentRegistrationApplication.java   (entry point)
  ├─ cache/        InMemoryCacheManager.java
  ├─ config/       StartupDataLoader.java  (seeds courses, warms caches)
  ├─ controller/   StudentController, AdminController, CourseController
  ├─ dto/          request/response objects
  ├─ entity/       Student, Course, FeeStatus (JPA entities mapped to Postgres tables)
  ├─ exception/    custom exceptions + GlobalExceptionHandler
  ├─ repository/   Spring Data JPA repositories
  └─ service/      interfaces + implementations (business logic)
src/main/resources/
  ├─ application.properties   (datasource config — EDIT THIS)
  └─ static/       index.html (student portal), admin.html (admin dashboard), css/js
database/schema.sql            (manual PostgreSQL DDL, optional — see below)
database/migration/            (non-destructive SQL migration for existing databases)
```

## How to run it in IntelliJ

1. **Install PostgreSQL** locally if you don't have it, and make sure it's running.
2. **Create the database.** Open psql or pgAdmin and run:
   ```sql
   CREATE DATABASE student_registration_db;
   ```
   You do **not** need to run `database/schema.sql` — Hibernate will create the
   tables automatically on first startup because `spring.jpa.hibernate.ddl-auto=update`.
   (If you'd rather create the tables yourself, run `database/schema.sql` in
   that database instead, then optionally change `ddl-auto` to `validate`.)
3. **Open the project in IntelliJ**: `File → Open` → select the
   `student-registration-app` folder (the one with `pom.xml`). IntelliJ will
   detect it as a Maven project and download dependencies automatically.
4. **Edit credentials**: open `src/main/resources/application.properties` and
   update `spring.datasource.username` / `spring.datasource.password` to match
   your local Postgres install.
5. **Run it**: open `StudentRegistrationApplication.java` and click the green
   ▶ Run button (or `Run → Run 'StudentRegistrationApplication'`).
6. Once you see `Student Registration App started!` in the console, open:
   - Student portal: http://localhost:8080/index.html
   - Admin dashboard: http://localhost:8080/admin.html

## API summary

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/courses` | List all courses |
| POST | `/api/students/register` | Student registers for a course |
| GET | `/api/students/{id}` | Student checks their own status |
| GET | `/api/admin/students` | Admin: list all students |
| GET | `/api/admin/students/paid` | Admin: list students who've paid |
| GET | `/api/admin/students/partially-paid` | Admin: list partially paid students |
| GET | `/api/admin/students/unpaid` | Admin: list students who haven't paid |
| PUT | `/api/admin/students/{id}` | Admin: update a student's details |
| PATCH | `/api/admin/students/{id}/fee-status` | Legacy route; returns 409 because status is derived from verified payments |
| DELETE | `/api/admin/students/{id}` | Admin: remove a student |
| GET | `/api/admin/stats` | Admin: total/paid/unpaid counts |

## Notes / things you could extend
- No Spring Security yet — anyone can hit `/api/admin/**`. Add
  `spring-boot-starter-security` + role-based access if you want real auth.
- Course fees are copied to each student at registration so later course
  price changes do not change an enrolled student's fee balance.
- Payment records are retained as a ledger. Enrollment payments and later
  instalments start as `PENDING`; only `VERIFIED` payments count as paid.
  Rejected payments remain in the history and no payment method is collected.
- Before upgrading an existing database, run
  `database/migration/V2__student_fee_management.sql` once. It adds the fee
  snapshot and payment ledger and migrates legacy `PAID` students as verified
  payments using the current course fee as the historical amount (the old
  schema did not retain the fee at enrollment). Do not run `database/schema.sql`
  against an existing database: that fresh-install script drops and recreates tables.
- Fee status is now derived from verified payments. The legacy
  `PATCH /api/admin/students/{id}/fee-status` route remains but returns HTTP
  409; use the payment review endpoints instead.
- The in-memory course/student caches remain process-local. Fee summaries and
  statistics are calculated from the database, not from stale cache counters.

## Fee management API

`POST /api/students/register` accepts an optional `initialPaymentAmount`.
The value is validated against the selected course fee and, when positive,
creates a pending payment. Its response includes `totalFees`, `totalPaid`,
`pendingAmount`, `remainingBalance`, `paymentPercentage`, and `feeStatus`.

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/students/{id}/fees` | Fee summary based on verified payments |
| GET | `/api/students/{id}/payments` | Payment history, newest first |
| POST | `/api/students/{id}/payments` | Add an instalment for review |
| GET | `/api/admin/students/{id}/fees` | Admin fee summary |
| GET | `/api/admin/students/{id}/payments` | Admin payment history |
| POST | `/api/admin/students/{id}/payments` | Admin records an instalment |
| PATCH | `/api/admin/payments/{paymentId}/verify` | Verify a pending payment |
| PATCH | `/api/admin/payments/{paymentId}/reject` | Reject a pending payment |

An instalment request requires `amount`, `paymentDate` (`YYYY-MM-DD`), and a
unique `idempotencyKey`:

```json
{
  "amount": 5000.00,
  "paymentDate": "2026-12-05",
  "idempotencyKey": "student-42-payment-001"
}
```

Pending instalments reserve available funds to prevent concurrent overpayment,
but do not reduce the reported remaining balance until verified. Admin endpoints
remain unauthenticated, matching the existing application's security model.
