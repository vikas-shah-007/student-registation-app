package com.studentapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the application.
 *
 * @SpringBootApplication is a convenience annotation that bundles together:
 *   - @Configuration      -> this class can define Spring beans
 *   - @EnableAutoConfiguration -> Spring Boot auto-configures beans based on
 *                                 the jars on the classpath (e.g. it sees
 *                                 spring-boot-starter-web and auto-configures
 *                                 an embedded Tomcat + DispatcherServlet)
 *   - @ComponentScan      -> scans this package and sub-packages for
 *                                 @Component/@Service/@Repository/@Controller
 *                                 classes and registers them as Spring beans
 *
 * When you click "Run" on this class in IntelliJ, Spring Boot:
 *   1. Starts an embedded Tomcat server on port 8080 (see application.properties)
 *   2. Creates the ApplicationContext (the IoC container)
 *   3. Scans and instantiates all our @Service / @Repository / @RestController beans
 *   4. Wires them together via Dependency Injection (constructor injection, see StudentServiceImpl)
 *   5. Connects to PostgreSQL using the datasource properties
 */
@SpringBootApplication
public class StudentRegistrationApplication {

    public static void main(String[] args) {
        SpringApplication.run(StudentRegistrationApplication.class, args);
        System.out.println("========================================================");
        System.out.println(" Student Registration App started!");
        System.out.println(" Student UI : http://localhost:8080/index.html");
        System.out.println(" Admin UI   : http://localhost:8080/admin.html");
        System.out.println("========================================================");
    }
}
