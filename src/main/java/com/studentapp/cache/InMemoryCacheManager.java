package com.studentapp.cache;

import com.studentapp.dto.StudentResponse;
import com.studentapp.entity.Course;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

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
 * 2) studentLookupCache / feeStatusCounters -> java.util.concurrent.ConcurrentHashMap
 *    Many HTTP requests hit the Spring app concurrently (Tomcat uses a thread
 *    pool - each request runs on its own thread). Since students are looked
 *    up, added and updated concurrently by different admin requests at the
 *    same time, we need a thread-safe map. ConcurrentHashMap allows safe
 *    concurrent reads/writes without locking the whole map (it stripes locks
 *    internally), unlike a plain HashMap which can corrupt its internal
 *    structure (or infinite-loop) under concurrent modification.
 *
 * This class is annotated @Component so Spring creates exactly ONE instance
 * (a singleton bean) and injects the SAME instance into every service that
 * needs it - that's what makes it usable as a shared, request-safe cache.
 */
@Component
public class InMemoryCacheManager {

    // ---- 1) Plain HashMap: read-mostly reference data, populated once at boot ----
    private final Map<String, Course> courseCatalog = new HashMap<>();

    // ---- 2) ConcurrentHashMap: mutated concurrently by many admin requests ----
    private final Map<Long, StudentResponse> studentLookupCache = new ConcurrentHashMap<>();

    // Real-time paid/unpaid tally, kept in sync every time a fee status changes,
    // so GET /api/admin/stats doesn't have to run a COUNT(*) query every call.
    // AtomicLong gives us thread-safe increment/decrement without synchronized blocks.
    private final Map<String, AtomicLong> feeStatusCounters = new ConcurrentHashMap<>();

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

    // ---------------- Fee status counters (ConcurrentHashMap + AtomicLong) ----------------

    public void incrementCounter(String feeStatusName) {
        // computeIfAbsent is atomic: avoids a race where two threads both see
        // "no entry yet" and both try to create the initial AtomicLong.
        feeStatusCounters.computeIfAbsent(feeStatusName, key -> new AtomicLong(0)).incrementAndGet();
    }

    public void decrementCounter(String feeStatusName) {
        feeStatusCounters.computeIfAbsent(feeStatusName, key -> new AtomicLong(0)).decrementAndGet();
    }

    public long getCounter(String feeStatusName) {
        AtomicLong counter = feeStatusCounters.get(feeStatusName);
        return counter == null ? 0L : counter.get();
    }

    public void setCounter(String feeStatusName, long value) {
        feeStatusCounters.computeIfAbsent(feeStatusName, key -> new AtomicLong(0)).set(value);
    }
}
