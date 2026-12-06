package com.studentapp.service;

import com.studentapp.cache.InMemoryCacheManager;
import com.studentapp.dto.FeeSummaryResponse;
import com.studentapp.dto.PaymentRequest;
import com.studentapp.dto.StudentRegistrationRequest;
import com.studentapp.entity.Course;
import com.studentapp.entity.FeeStatus;
import com.studentapp.entity.Payment;
import com.studentapp.entity.PaymentStatus;
import com.studentapp.entity.Student;
import com.studentapp.exception.PaymentConflictException;
import com.studentapp.repository.PaymentRepository;
import com.studentapp.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentServiceImplTest {

    private static final BigDecimal FEES = new BigDecimal("20000.00");

    @Mock
    private StudentRepository studentRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private CourseService courseService;
    @Mock
    private InMemoryCacheManager cacheManager;

    @InjectMocks
    private StudentServiceImpl service;

    private Course course;
    private Student student;

    @BeforeEach
    void setUp() {
        course = new Course("CS101", "Computer Science", "Course", FEES, 6);
        student = new Student("A Student", "student@example.com", "1234567890", course);
        student.setId(7L);
    }

    @Test
    void registrationWithoutPaymentStartsUnpaid() {
        StudentRegistrationRequest request = registrationRequest(BigDecimal.ZERO);
        when(studentRepository.existsByEmail(request.getEmail())).thenReturn(false);
        when(courseService.getCourseByCode("CS101")).thenReturn(course);
        when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> {
            Student saved = invocation.getArgument(0);
            saved.setId(7L);
            return saved;
        });
        stubTotals(BigDecimal.ZERO, BigDecimal.ZERO);

        var response = service.registerStudent(request);

        assertEquals(FeeStatus.UNPAID, response.getFeeStatus());
        assertEquals(FEES, response.getTotalFees());
        assertEquals(new BigDecimal("20000.00"), response.getRemainingBalance());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void registrationWithInitialPartialPaymentCreatesPendingEntry() {
        StudentRegistrationRequest request = registrationRequest(new BigDecimal("5000.00"));
        when(studentRepository.existsByEmail(request.getEmail())).thenReturn(false);
        when(courseService.getCourseByCode("CS101")).thenReturn(course);
        when(studentRepository.save(any(Student.class))).thenReturn(student);
        when(paymentRepository.sumAmountByStudentAndStatus(7L, PaymentStatus.VERIFIED))
                .thenReturn(BigDecimal.ZERO);
        when(paymentRepository.sumAmountByStudentAndStatus(7L, PaymentStatus.PENDING))
                .thenReturn(new BigDecimal("5000.00"));

        var response = service.registerStudent(request);

        assertEquals(new BigDecimal("5000.00"), response.getPendingAmount());
        assertEquals(BigDecimal.ZERO, response.getTotalPaid());
        assertEquals(FeeStatus.UNPAID, response.getFeeStatus());
        verify(paymentRepository).save(argThat(payment ->
                payment.getAmount().compareTo(new BigDecimal("5000.00")) == 0
                        && payment.getStatus() == PaymentStatus.PENDING));
    }

    @Test
    void registrationRejectsInitialPaymentGreaterThanCourseFees() {
        StudentRegistrationRequest request = registrationRequest(new BigDecimal("20000.01"));
        when(studentRepository.existsByEmail(request.getEmail())).thenReturn(false);
        when(courseService.getCourseByCode("CS101")).thenReturn(course);

        assertThrows(IllegalArgumentException.class, () -> service.registerStudent(request));
        verify(studentRepository, never()).save(any());
    }

    @Test
    void feeSummaryCalculatesNoPartialAndFullPaymentStatuses() {
        when(studentRepository.findById(7L)).thenReturn(Optional.of(student));

        stubTotals(BigDecimal.ZERO, BigDecimal.ZERO);
        FeeSummaryResponse unpaid = service.getFeeDetails(7L);
        assertEquals(FeeStatus.UNPAID, unpaid.getPaymentStatus());
        assertEquals(new BigDecimal("0.00"), unpaid.getPaymentPercentage());

        stubTotals(new BigDecimal("5000.00"), BigDecimal.ZERO);
        FeeSummaryResponse partial = service.getFeeDetails(7L);
        assertEquals(FeeStatus.PARTIALLY_PAID, partial.getPaymentStatus());
        assertEquals(new BigDecimal("25.00"), partial.getPaymentPercentage());
        assertEquals(new BigDecimal("15000.00"), partial.getRemainingBalance());

        stubTotals(FEES, BigDecimal.ZERO);
        FeeSummaryResponse paid = service.getFeeDetails(7L);
        assertEquals(FeeStatus.PAID, paid.getPaymentStatus());
        assertEquals(new BigDecimal("0.00"), paid.getRemainingBalance());
    }

    @Test
    void feeSummaryUsesSumOfMultipleVerifiedInstalmentsAndIgnoresPending() {
        when(studentRepository.findById(7L)).thenReturn(Optional.of(student));
        stubTotals(new BigDecimal("7500.00"), new BigDecimal("1000.00"));

        FeeSummaryResponse summary = service.getFeeDetails(7L);

        assertEquals(new BigDecimal("7500.00"), summary.getTotalPaid());
        assertEquals(new BigDecimal("1000.00"), summary.getPendingAmount());
        assertEquals(new BigDecimal("37.50"), summary.getPaymentPercentage());
    }

    @Test
    void negativePaymentIsRejected() {
        when(studentRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(student));
        PaymentRequest request = paymentRequest("-1.00", "negative-key");

        assertThrows(IllegalArgumentException.class, () -> service.addPayment(7L, request));
    }

    @Test
    void paymentCannotExceedVerifiedAndPendingBalance() {
        when(studentRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(student));
        stubTotals(new BigDecimal("150.00"), BigDecimal.ZERO);

        assertThrows(IllegalArgumentException.class,
                () -> service.addPayment(7L, paymentRequest("19851.00", "overpay-key")));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void subsequentPaymentStartsPendingAndRequiresUniqueKey() {
        when(studentRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(student));
        when(paymentRepository.sumAmountByStudentAndStatus(7L, PaymentStatus.VERIFIED))
                .thenReturn(new BigDecimal("5000.00"));
        when(paymentRepository.sumAmountByStudentAndStatus(7L, PaymentStatus.PENDING))
                .thenReturn(BigDecimal.ZERO);
        when(paymentRepository.existsByIdempotencyKey("installment-2")).thenReturn(false);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.addPayment(7L, paymentRequest("2500.00", "installment-2"));

        assertEquals(PaymentStatus.PENDING, response.getStatus());
        assertEquals(new BigDecimal("2500.00"), response.getAmount());
    }

    @Test
    void duplicatePaymentKeyIsRejected() {
        when(studentRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(student));
        when(paymentRepository.existsByIdempotencyKey("duplicate-key")).thenReturn(true);

        assertThrows(PaymentConflictException.class,
                () -> service.addPayment(7L, paymentRequest("100.00", "duplicate-key")));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void rejectedPaymentDoesNotIncreaseVerifiedTotal() {
        Payment payment = new Payment(student, new BigDecimal("5000.00"),
                LocalDate.of(2026, 12, 5), "reject-key");
        when(paymentRepository.findById(18L)).thenReturn(Optional.of(payment));
        when(studentRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(student));
        when(paymentRepository.findByIdAndStudentId(18L, 7L)).thenReturn(Optional.of(payment));
        when(paymentRepository.save(payment)).thenReturn(payment);

        var response = service.reviewPayment(18L, PaymentStatus.REJECTED);

        assertEquals(PaymentStatus.REJECTED, response.getStatus());
        verify(paymentRepository, never())
                .sumAmountByStudentAndStatus(7L, PaymentStatus.VERIFIED);
    }

    @Test
    void verifiedPaymentUpdatesDerivedStudentStatus() {
        Payment payment = new Payment(student, new BigDecimal("5000.00"),
                LocalDate.of(2026, 12, 5), "verify-key");
        when(paymentRepository.findById(18L)).thenReturn(Optional.of(payment));
        when(studentRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(student));
        when(paymentRepository.findByIdAndStudentId(18L, 7L)).thenReturn(Optional.of(payment));
        when(paymentRepository.save(payment)).thenReturn(payment);
        when(paymentRepository.sumAmountByStudentAndStatus(7L, PaymentStatus.VERIFIED))
                .thenReturn(new BigDecimal("5000.00"));
        when(studentRepository.save(student)).thenReturn(student);

        var response = service.reviewPayment(18L, PaymentStatus.VERIFIED);

        assertEquals(PaymentStatus.VERIFIED, response.getStatus());
        assertEquals(FeeStatus.PARTIALLY_PAID, student.getFeeStatus());
        verify(studentRepository).save(student);
    }

    @Test
    void verifyingFinalInstalmentMarksStudentPaid() {
        Payment payment = new Payment(student, new BigDecimal("20000.00"),
                LocalDate.of(2026, 12, 5), "verify-full-key");
        when(paymentRepository.findById(19L)).thenReturn(Optional.of(payment));
        when(studentRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(student));
        when(paymentRepository.findByIdAndStudentId(19L, 7L)).thenReturn(Optional.of(payment));
        when(paymentRepository.save(payment)).thenReturn(payment);
        when(paymentRepository.sumAmountByStudentAndStatus(7L, PaymentStatus.VERIFIED))
                .thenReturn(FEES);
        when(studentRepository.save(student)).thenReturn(student);

        service.reviewPayment(19L, PaymentStatus.VERIFIED);

        assertEquals(FeeStatus.PAID, student.getFeeStatus());
    }

    private StudentRegistrationRequest registrationRequest(BigDecimal amount) {
        StudentRegistrationRequest request = new StudentRegistrationRequest();
        request.setName("A Student");
        request.setEmail("student@example.com");
        request.setPhone("1234567890");
        request.setCourseCode("CS101");
        request.setInitialPaymentAmount(amount);
        return request;
    }

    private PaymentRequest paymentRequest(String amount, String key) {
        PaymentRequest request = new PaymentRequest();
        request.setAmount(new BigDecimal(amount));
        request.setPaymentDate(LocalDate.of(2026, 12, 5));
        request.setIdempotencyKey(key);
        return request;
    }

    private void stubTotals(BigDecimal verified, BigDecimal pending) {
        when(paymentRepository.sumAmountByStudentAndStatus(7L, PaymentStatus.VERIFIED)).thenReturn(verified);
        when(paymentRepository.sumAmountByStudentAndStatus(7L, PaymentStatus.PENDING)).thenReturn(pending);
    }
}
