# Student Registration App (Spring Boot + PostgreSQL)

A small full-stack demo: students register for a course, admins manage students
and track fee payments. Built to showcase core Spring Boot + Java concepts with
comments explaining what each piece does.

## Concepts demonstrated
- **Dependency Injection** — constructor injection everywhere (controllers ← services ← repositories/cache)
- **Layered architecture** — Controller → Service (interface + impl) → Repository → PostgreSQL
- **Spring Data JPA** — auto-generated queries, `@Entity`/`@ManyToOne` mapping
- **HashMap** — `InMemoryCacheManager.courseCatalog`, warmed once at startup (`StartupDataLoader`)
- **ConcurrentHashMap** — `InMemoryCacheManager.studentLookupCache` + `feeStatusCounters`, safely mutated by concurrent HTTP requests
- **AtomicLong** — thread-safe paid/unpaid counters
- **Enums** — `FeeStatus` (`PAID` / `UNPAID`)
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
| GET | `/api/admin/students/unpaid` | Admin: list students who haven't paid |
| PUT | `/api/admin/students/{id}` | Admin: update a student's details |
| PATCH | `/api/admin/students/{id}/fee-status` | Admin: mark paid/unpaid |
| DELETE | `/api/admin/students/{id}` | Admin: remove a student |
| GET | `/api/admin/stats` | Admin: total/paid/unpaid counts |

## Notes / things you could extend
- No Spring Security yet — anyone can hit `/api/admin/**`. Add
  `spring-boot-starter-security` + role-based access if you want real auth.
- The in-memory caches (`InMemoryCacheManager`) live only in application
  memory — they reset on restart, but `StartupDataLoader` re-warms them from
  the database every time the app boots, so the numbers stay correct.
