package com.studentapp.service;

import com.studentapp.cache.InMemoryCacheManager;
import com.studentapp.dto.*;
import com.studentapp.entity.*;
import com.studentapp.exception.*;
import com.studentapp.repository.PaymentRepository;
import com.studentapp.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class StudentServiceImpl implements StudentService {

    private final StudentRepository studentRepository;
    private final PaymentRepository paymentRepository;
    private final CourseService courseService;
    private final InMemoryCacheManager cacheManager;

    public StudentServiceImpl(StudentRepository studentRepository,
                              PaymentRepository paymentRepository,
                              CourseService courseService,
                              InMemoryCacheManager cacheManager) {
        this.studentRepository = studentRepository;
        this.paymentRepository = paymentRepository;
        this.courseService = courseService;
        this.cacheManager = cacheManager;
    }

    @Override
    @Transactional
    public StudentResponse registerStudent(StudentRegistrationRequest request) {
        if (studentRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEmailException(request.getEmail());
        }

        Course course = courseService.getCourseByCode(request.getCourseCode());
        BigDecimal initialAmount = request.getInitialPaymentAmount();
        if (initialAmount == null) {
            throw new IllegalArgumentException("Initial payment amount cannot be null");
        }
        validateAmount(initialAmount);
        if (initialAmount.compareTo(course.getFees()) > 0) {
            throw new IllegalArgumentException("Initial payment cannot exceed total course fees");
        }

        Student saved = studentRepository.save(
                new Student(request.getName(), request.getEmail(), request.getPhone(), course));
        if (initialAmount.signum() > 0) {
            paymentRepository.save(new Payment(saved, initialAmount, LocalDate.now(),
                    "registration-" + UUID.randomUUID()));
        }
        return cache(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentResponse getStudentById(Long id) {
        StudentResponse cached = cacheManager.getCachedStudent(id);
        if (cached != null) {
            return cached;
        }
        return cache(findStudentOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentResponse> getAllStudents() {
        return studentRepository.findAll().stream()
                .map(this::toStudentResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentResponse> getStudentsByFeeStatus(FeeStatus feeStatus) {
        return studentRepository.findByFeeStatus(feeStatus).stream()
                .map(this::toStudentResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public StudentResponse updateStudent(Long id, StudentUpdateRequest request) {
        Student student = findStudentOrThrow(id);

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
            student.setCourse(courseService.getCourseByCode(request.getCourseCode()));
        }

        Student saved = studentRepository.save(student);
        cacheManager.evictStudent(id);
        return cache(saved);
    }

    @Override
    @Transactional
    public void deleteStudent(Long id) {
        Student student = findStudentOrThrow(id);
        studentRepository.delete(student);
        cacheManager.evictStudent(id);
    }

    @Override
    @Transactional(readOnly = true)
    public StatsResponse getStats() {
        long paid = studentRepository.countByFeeStatus(FeeStatus.PAID);
        long unpaid = studentRepository.countByFeeStatus(FeeStatus.UNPAID);
        long partiallyPaid = studentRepository.countByFeeStatus(FeeStatus.PARTIALLY_PAID);
        return new StatsResponse(paid + unpaid + partiallyPaid, paid, unpaid, partiallyPaid);
    }

    @Override
    @Transactional(readOnly = true)
    public FeeSummaryResponse getFeeDetails(Long studentId) {
        return feeSummary(findStudentOrThrow(studentId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentHistory(Long studentId) {
        findStudentOrThrow(studentId);
        return paymentRepository.findByStudentIdOrderByPaymentDateDescIdDesc(studentId).stream()
                .map(PaymentResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public PaymentResponse addPayment(Long studentId, PaymentRequest request) {
        Student student = lockStudentOrThrow(studentId);
        validateAmount(request.getAmount());
        if (request.getAmount().signum() == 0) {
            throw new IllegalArgumentException("Payment amount must be greater than zero");
        }
        if (request.getIdempotencyKey() == null || request.getIdempotencyKey().isBlank()) {
            throw new IllegalArgumentException("Idempotency key is required");
        }
        if (paymentRepository.existsByIdempotencyKey(request.getIdempotencyKey())) {
            throw new PaymentConflictException("This payment request has already been processed");
        }

        BigDecimal paid = paymentTotal(studentId, PaymentStatus.VERIFIED);
        BigDecimal pending = paymentTotal(studentId, PaymentStatus.PENDING);
        BigDecimal available = student.getTotalFees().subtract(paid).subtract(pending);
        if (request.getAmount().compareTo(available) > 0) {
            throw new IllegalArgumentException("Payment exceeds the remaining amount available for payment");
        }

        Payment payment = paymentRepository.save(new Payment(student, request.getAmount(),
                request.getPaymentDate(), request.getIdempotencyKey()));
        cacheManager.evictStudent(studentId);
        return PaymentResponse.fromEntity(payment);
    }

    @Override
    @Transactional
    public PaymentResponse reviewPayment(Long paymentId, PaymentStatus newStatus) {
        if (newStatus != PaymentStatus.VERIFIED && newStatus != PaymentStatus.REJECTED) {
            throw new IllegalArgumentException("A payment can only be verified or rejected");
        }

        Payment existing = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException(paymentId));
        Student student = lockStudentOrThrow(existing.getStudent().getId());
        Payment payment = paymentRepository.findByIdAndStudentId(paymentId, student.getId())
                .orElseThrow(() -> new PaymentNotFoundException(paymentId));
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new PaymentConflictException("Only pending payments can be reviewed");
        }

        payment.setStatus(newStatus);
        Payment reviewed = paymentRepository.save(payment);
        if (newStatus == PaymentStatus.VERIFIED) {
            BigDecimal paid = paymentTotal(student.getId(), PaymentStatus.VERIFIED);
            student.setFeeStatus(StudentResponse.calculateFeeStatus(paid, student.getTotalFees()));
            studentRepository.save(student);
        }
        cacheManager.evictStudent(student.getId());
        return PaymentResponse.fromEntity(reviewed);
    }

    private StudentResponse cache(Student student) {
        StudentResponse response = toStudentResponse(student);
        cacheManager.cacheStudent(student.getId(), response);
        return response;
    }

    private StudentResponse toStudentResponse(Student student) {
        BigDecimal paid = paymentTotal(student.getId(), PaymentStatus.VERIFIED);
        BigDecimal pending = paymentTotal(student.getId(), PaymentStatus.PENDING);
        return StudentResponse.fromEntity(student, paid, pending);
    }

    private FeeSummaryResponse feeSummary(Student student) {
        return FeeSummaryResponse.fromStudent(student,
                paymentTotal(student.getId(), PaymentStatus.VERIFIED),
                paymentTotal(student.getId(), PaymentStatus.PENDING));
    }

    private BigDecimal paymentTotal(Long studentId, PaymentStatus status) {
        BigDecimal total = paymentRepository.sumAmountByStudentAndStatus(studentId, status);
        return total == null ? BigDecimal.ZERO : total;
    }

    private Student lockStudentOrThrow(Long id) {
        return studentRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new StudentNotFoundException(id));
    }

    private Student findStudentOrThrow(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new StudentNotFoundException(id));
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.signum() < 0 || amount.scale() > 2 || amount.precision() > 10) {
            throw new IllegalArgumentException("Payment amount must be non-negative with at most 2 decimal places");
        }
    }
}
