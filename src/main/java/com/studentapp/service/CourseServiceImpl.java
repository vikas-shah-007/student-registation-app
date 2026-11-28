package com.studentapp.service;

import com.studentapp.cache.InMemoryCacheManager;
import com.studentapp.entity.Course;
import com.studentapp.exception.CourseNotFoundException;
import com.studentapp.repository.CourseRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @Service marks this as a Spring-managed bean in the "service layer"
 * (business logic sits here, between controllers and repositories).
 *
 * DEPENDENCY INJECTION: the constructor asks for a CourseRepository and an
 * InMemoryCacheManager. Spring's IoC container looks at its registry of
 * beans, finds one of each type, and "injects" them here automatically when
 * it creates this object. We never write `new CourseRepositoryImpl()`
 * anywhere - Spring Data JPA generates that implementation for us at runtime
 * and Spring wires it in.
 */
@Service
public class CourseServiceImpl implements CourseService {

    private final CourseRepository courseRepository;
    private final InMemoryCacheManager cacheManager;

    public CourseServiceImpl(CourseRepository courseRepository, InMemoryCacheManager cacheManager) {
        this.courseRepository = courseRepository;
        this.cacheManager = cacheManager;
    }

    @Override
    public List<Course> getAllCourses() {
        return courseRepository.findAll();
    }

    @Override
    public Course getCourseByCode(String code) {
        // Try the fast in-memory HashMap cache first (no DB round-trip)...
        Course cached = cacheManager.getCourseFromCache(code);
        if (cached != null) {
            return cached;
        }
        // ...fall back to the database if it's a cache miss (e.g. cache not
        // warmed yet, or course was added after startup).
        return courseRepository.findByCode(code)
                .orElseThrow(() -> new CourseNotFoundException(code));
    }
}
