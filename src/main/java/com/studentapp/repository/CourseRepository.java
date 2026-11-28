package com.studentapp.repository;

import com.studentapp.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Spring Data JPA repository.
 * By extending JpaRepository<Course, Long> we get findAll(), findById(), save(),
 * deleteById() etc. implemented FOR FREE - Spring generates the implementation
 * at runtime via a dynamic proxy, no SQL written by us.
 *
 * Declaring a method following Spring Data's naming convention
 * (findBy + fieldName) is enough for Spring to auto-generate the query -
 * this becomes "SELECT * FROM courses WHERE code = ?" under the hood.
 */
public interface CourseRepository extends JpaRepository<Course, Long> {
    Optional<Course> findByCode(String code);
}
