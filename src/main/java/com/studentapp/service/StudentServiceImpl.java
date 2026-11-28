package com.studentapp.service;

import com.studentapp.cache.InMemoryCacheManager;
import com.studentapp.dto.StatsResponse;
import com.studentapp.dto.StudentRegistrationRequest;
import com.studentapp.dto.StudentResponse;
import com.studentapp.dto.StudentUpdateRequest;
import com.studentapp.entity.Course;
import com.studentapp.entity.FeeStatus;
import com.studentapp.entity.Student;
import com.studentapp.exception.DuplicateEmailException;
import com.studentapp.exception.StudentNotFoundException;
import com.studentapp.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Business logic for everything student-related: registration, lookup,
 * updates, and fee-status tracking.
 *
 * Constructor-injected dependencies (DEPENDENCY INJECTION):
 *  - StudentRepository  -> talks to the "students" table in PostgreSQL
 *  - CourseService      -> resolves a course code to a Course entity
 *  - InMemoryCacheManager -> ConcurrentHashMap-backed cache used to avoid
 *    hitting the DB for every single "get student by id" call, and to keep a
 *    running PAID/UNPAID tally without a COUNT query on every stats request.
 */
@Service
public class StudentServiceImpl implements StudentService {

    private final StudentRepository studentRepository;
    private final CourseService courseService;
    private final InMemoryCacheManager cacheManager;

    public StudentServiceImpl(StudentRepository studentRepository,
                               CourseService courseService,
                               InMemoryCacheManager cacheManager) {
        this.studentRepository = studentRepository;
        this.courseService = courseService;
        this.cacheManager = cacheManager;
    }

    /**
     * @Transactional ensures the whole method runs in a single DB transaction:
     * if anything fails halfway through, everything is rolled back so we never
     * end up with half-saved data.
     */
    @Override
    @Transactional
    public StudentResponse registerStudent(StudentRegistrationRequest request) {
        // Business rule check BEFORE hitting the DB with an insert -
        // throws a custom exception that GlobalExceptionHandler turns into HTTP 409.
        if (studentRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEmailException(request.getEmail());
        }

        // Resolve the course the student picked (throws CourseNotFoundException -> 404 if invalid)
        Course course = courseService.getCourseByCode(request.getCourseCode());

        Student student = new Student(request.getName(), request.getEmail(), request.getPhone(), course);
        Student saved = studentRepository.save(student); // INSERT INTO students ...

        // New student always starts UNPAID -> keep the concurrent counter in sync
        cacheManager.incrementCounter(FeeStatus.UNPAID.name());

        StudentResponse response = StudentResponse.fromEntity(saved);
        cacheManager.cacheStudent(saved.getId(), response);
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    // readOnly=true keeps a DB session open for the duration of this method
    // (needed because Course is @ManyToOne(fetch = LAZY) - fromEntity() below
    // triggers the lazy load when it calls student.getCourse().getName()).
    // Without this, calling getCourse() outside of a transaction would throw
    // LazyInitializationException once open-in-view is disabled.
    public StudentResponse getStudentById(Long id) {
        // Cache-aside pattern: check the ConcurrentHashMap first...
        StudentResponse cached = cacheManager.getCachedStudent(id);
        if (cached != null) {
            return cached;
        }
        // ...cache miss -> load from PostgreSQL, then populate the cache for next time.
        Student student = findStudentOrThrow(id);
        StudentResponse response = StudentResponse.fromEntity(student);
        cacheManager.cacheStudent(id, response);
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentResponse> getAllStudents() {
        // Java Streams: map every Student entity -> StudentResponse DTO and collect to a List
        return studentRepository.findAll()
                .stream()
                .map(StudentResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentResponse> getStudentsByFeeStatus(FeeStatus feeStatus) {
        return studentRepository.findByFeeStatus(feeStatus)
                .stream()
                .map(StudentResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public StudentResponse updateStudent(Long id, StudentUpdateRequest request) {
        Student student = findStudentOrThrow(id);

        // Only overwrite fields that were actually supplied in the request -
        // this is what makes it a "partial update" (PATCH-like behaviour).
        if (request.getName() != null && !request.getName().isBlank()) {
            student.setName(request.getName());
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            student.setEmail(request.getEmail());
        }
        if (request.getPhone() != null && !request.getPhone().isBlank()) {
            student.setPhone(request.getPhone());
        }
        if (request.getCourseCode() != null && !request.getCourseCode().isBlank()) {
            Course newCourse = courseService.getCourseByCode(request.getCourseCode());
            student.setCourse(newCourse);
        }

        Student saved = studentRepository.save(student); // UPDATE students SET ... WHERE id = ?
        StudentResponse response = StudentResponse.fromEntity(saved);
        cacheManager.cacheStudent(id, response); // refresh cache with the new values
        return response;
    }

    @Override
    @Transactional
    public StudentResponse updateFeeStatus(Long id, FeeStatus newStatus) {
        Student student = findStudentOrThrow(id);
        FeeStatus oldStatus = student.getFeeStatus();

        if (oldStatus != newStatus) {
            student.setFeeStatus(newStatus);
            studentRepository.save(student);

            // Keep the ConcurrentHashMap counters accurate: move one from the
            // old bucket to the new bucket atomically.
            cacheManager.decrementCounter(oldStatus.name());
            cacheManager.incrementCounter(newStatus.name());
        }

        StudentResponse response = StudentResponse.fromEntity(student);
        cacheManager.cacheStudent(id, response);
        return response;
    }

    @Override
    @Transactional
    public void deleteStudent(Long id) {
        Student student = findStudentOrThrow(id);
        cacheManager.decrementCounter(student.getFeeStatus().name());
        studentRepository.delete(student);
        cacheManager.evictStudent(id); // remove stale entry from the cache
    }

    @Override
    public StatsResponse getStats() {
        long paid = cacheManager.getCounter(FeeStatus.PAID.name());
        long unpaid = cacheManager.getCounter(FeeStatus.UNPAID.name());
        return new StatsResponse(paid + unpaid, paid, unpaid);
    }

    /**
     * Small private helper - Java's Optional forces us to explicitly decide
     * what happens on a missing record instead of risking a silent NullPointerException.
     */
    private Student findStudentOrThrow(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new StudentNotFoundException(id));
    }
}
