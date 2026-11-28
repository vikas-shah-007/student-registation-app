package com.studentapp.service;

import com.studentapp.entity.Course;

import java.util.List;

/**
 * Service INTERFACE - the contract. Controllers depend on this interface,
 * not on the concrete implementation class. This is "programming to an
 * interface", a core Spring/DI principle: it lets us swap the implementation
 * (e.g. add a caching decorator, or a mock in tests) without touching the
 * controller code at all.
 */
public interface CourseService {
    List<Course> getAllCourses();
    Course getCourseByCode(String code);
}
