package com.studentapp.cache;

import com.studentapp.dto.StudentResponse;
import com.studentapp.entity.Course;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * This class exists purely to demonstrate two core Java collection types used
 * for two DIFFERENT purposes, and why the choice between them matters:
 *
 * 1) courseCatalog -> java.util.HashMap
 *    Loaded ONCE at application startup (see StartupDataLoader) with a small,
 *    rarely-changing dataset (the list of courses). Because it is populated
 *    single-threaded at boot and only ever READ afterwards on the request
 *    path, a plain HashMap is fine and slightly faster than a concurrent one
 *    (no locking/striping overhead). If you needed to add/remove courses at
 *    runtime from multiple threads, you'd have to synchronize access manually
 *    or switch to ConcurrentHashMap - which is exactly what we do below for
 *    data that DOES change concurrently.
 *
 * 2) studentLookupCache -> java.util.concurrent.ConcurrentHashMap
 *    Many HTTP requests hit the Spring app concurrently (Tomcat uses a thread
 *    pool - each request runs on its own thread). ConcurrentHashMap allows
 *    safe concurrent reads/writes without locking the whole map.
 *
 * This class is annotated @Component so Spring creates exactly ONE instance
 * (a singleton bean) and injects the SAME instance into every service that
 * needs it - that's what makes it usable as a shared, request-safe cache.
 */
@Component
public class InMemoryCacheManager {

    // ---- 1) Plain HashMap: read-mostly reference data, populated once at boot ----
    private final Map<String, Course> courseCatalog = new HashMap<>();

    // ---- 2) ConcurrentHashMap: mutated concurrently by requests ----
    private final Map<Long, StudentResponse> studentLookupCache = new ConcurrentHashMap<>();

    // ---------------- Course catalog (HashMap) ----------------

    public void loadCourses(Map<String, Course> courses) {
        courseCatalog.clear();
        courseCatalog.putAll(courses);
    }

    public Course getCourseFromCache(String code) {
        return courseCatalog.get(code);
    }

    public Map<String, Course> getAllCachedCourses() {
        return courseCatalog;
    }

    // ---------------- Student lookup cache (ConcurrentHashMap) ----------------

    public void cacheStudent(Long id, StudentResponse student) {
        studentLookupCache.put(id, student);
    }

    public StudentResponse getCachedStudent(Long id) {
        return studentLookupCache.get(id);
    }

    public void evictStudent(Long id) {
        studentLookupCache.remove(id);
    }

    public void clearStudentCache() {
        studentLookupCache.clear();
    }

}
