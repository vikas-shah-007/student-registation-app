package com.studentapp.config;

import com.studentapp.cache.InMemoryCacheManager;
import com.studentapp.entity.Course;
import com.studentapp.entity.FeeStatus;
import com.studentapp.repository.CourseRepository;
import com.studentapp.repository.StudentRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * CommandLineRunner beans have their run() method executed automatically by
 * Spring Boot right after the application context has started - useful for
 * "do this once at boot" logic.
 *
 * Responsibilities here:
 *  1. If the courses table is empty (fresh DB), insert a few default courses.
 *  2. Warm up the HashMap course cache from whatever is in the DB.
 *  3. Warm up the ConcurrentHashMap fee-status counters from the DB so the
 *     stats endpoint is correct immediately, even after a server restart.
 *
 * Dependency Injection in action: Spring sees this class needs a
 * CourseRepository, StudentRepository and InMemoryCacheManager, and because
 * each of those is itself a Spring-managed bean, it constructs this object by
 * passing them into the constructor automatically - we never call `new`.
 */
@Component
public class StartupDataLoader implements CommandLineRunner {

    private final CourseRepository courseRepository;
    private final StudentRepository studentRepository;
    private final InMemoryCacheManager cacheManager;

    // Constructor injection (the recommended form of DI in Spring - makes
    // dependencies explicit, final, and easy to unit test with plain `new`).
    public StartupDataLoader(CourseRepository courseRepository,
                              StudentRepository studentRepository,
                              InMemoryCacheManager cacheManager) {
        this.courseRepository = courseRepository;
        this.studentRepository = studentRepository;
        this.cacheManager = cacheManager;
    }

    @Override
    public void run(String... args) {
        seedCoursesIfEmpty();
        warmUpCourseCache();
        warmUpFeeCounters();
    }

    private void seedCoursesIfEmpty() {
        if (courseRepository.count() == 0) {
            List<Course> defaults = List.of(
                    new Course("CS101", "Computer Science Fundamentals", "Intro to programming, data structures & algorithms", new BigDecimal("15000.00"), 6),
                    new Course("MATH201", "Applied Mathematics", "Calculus, linear algebra and statistics", new BigDecimal("10000.00"), 4),
                    new Course("BUS301", "Business Administration", "Management, finance and marketing basics", new BigDecimal("18000.00"), 8),
                    new Course("DES101", "UI/UX Design", "Design principles, Figma, and prototyping", new BigDecimal("12000.00"), 3)
            );
            courseRepository.saveAll(defaults);
            System.out.println("Seeded " + defaults.size() + " default courses into PostgreSQL.");
        }
    }

    private void warmUpCourseCache() {
        // Core Java concept: build a HashMap from the DB result set, keyed by course code
        Map<String, Course> map = new HashMap<>();
        for (Course c : courseRepository.findAll()) {
            map.put(c.getCode(), c);
        }
        cacheManager.loadCourses(map);
        System.out.println("Course cache warmed with " + map.size() + " courses.");
    }

    private void warmUpFeeCounters() {
        long paid = studentRepository.countByFeeStatus(FeeStatus.PAID);
        long unpaid = studentRepository.countByFeeStatus(FeeStatus.UNPAID);
        cacheManager.setCounter(FeeStatus.PAID.name(), paid);
        cacheManager.setCounter(FeeStatus.UNPAID.name(), unpaid);
        System.out.println("Fee counters warmed -> PAID: " + paid + ", UNPAID: " + unpaid);
    }
}
