package com.jobtracker;

// @SpringBootApplication is a shortcut that combines three annotations:
//   1. @Configuration       — This class can define Spring "beans" (managed objects)
//   2. @EnableAutoConfiguration — Spring Boot auto-configures components based on classpath
//   3. @ComponentScan       — Scans this package (and sub-packages) for Spring components
// This single annotation is what makes Spring Boot "magic" work.
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * JobTrackerApplication — The main entry point of our Spring Boot application.
 *
 * Think of this class as the "ignition key" of a car.
 * When you run this, Spring Boot:
 *   1. Starts an embedded Tomcat web server (no separate install needed)
 *   2. Scans all classes in this package for components (controllers, services, etc.)
 *   3. Auto-configures the H2 database based on our application.properties
 *   4. Makes the app available at http://localhost:8080
 *
 * SOLID Principle — Single Responsibility:
 *   This class does ONE thing only: start the application.
 *   All other logic belongs in dedicated classes (controllers, services, etc.)
 */
@SpringBootApplication
public class JobTrackerApplication {

    /**
     * main() — The standard Java entry point.
     *
     * SpringApplication.run() does all the heavy lifting:
     *   - It reads application.properties for configuration
     *   - It creates the Spring "application context" (the container that manages all your objects)
     *   - It starts the embedded web server
     *
     * @param args Command-line arguments (we don't use them now, but it's standard to include)
     */
    public static void main(String[] args) {
        // This one line boots the entire Spring application.
        // Pass the current class so Spring knows where to start component scanning.
        SpringApplication.run(JobTrackerApplication.class, args);
    }
}
