package com.studentapp.controller;

import com.studentapp.entity.Course;
import com.studentapp.service.CourseService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * @RestController = @Controller + @ResponseBody: every method's return value
 * is serialized straight to JSON in the HTTP response body (Jackson does this
 * automatically because spring-boot-starter-web is on the classpath).
 */
@RestController
@RequestMapping("/api/courses")
public class CourseController {

    private final CourseService courseService;

    // Constructor injection - Spring supplies the CourseServiceImpl bean automatically.
    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    // GET /api/courses -> used by the registration form to populate the course dropdown
    @GetMapping
    public List<Course> getAllCourses() {
        return courseService.getAllCourses();
    }
}
