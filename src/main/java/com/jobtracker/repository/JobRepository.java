package com.jobtracker.repository;

import com.jobtracker.model.Job;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * JobRepository — The data access layer for the Job entity.
 *
 * DESIGN PATTERN — Repository Pattern:
 *   This interface acts as an abstraction over the database.
 *   The rest of the application (services, controllers) never writes SQL directly.
 *   They ask this repository for data, and the repository handles the details.
 *   This makes the code easier to test (you can mock the repository) and
 *   easier to swap databases later (H2 → PostgreSQL → MongoDB) with zero logic changes.
 *
 * HOW IT WORKS:
 *   We extend JpaRepository<Job, Long> where:
 *     - Job  = the Entity type this repository manages
 *     - Long = the type of the primary key (our Job.id is a Long)
 *
 *   Spring Data JPA sees this interface at startup and automatically generates
 *   a full implementation class with all standard CRUD methods. No @Impl class needed.
 *
 * @Repository tells Spring this is a data-access component.
 *   Spring will also translate any database exceptions into Spring's
 *   unified exception hierarchy (so you don't deal with raw SQL exceptions).
 */
@Repository
public interface JobRepository extends JpaRepository<Job, Long> {

    // =========================================================================
    // BUILT-IN METHODS (inherited from JpaRepository — no code needed!)
    // =========================================================================
    //
    // These come for free just by extending JpaRepository:
    //
    //   List<Job> findAll()              → Get all jobs
    //   Optional<Job> findById(Long id)  → Get one job by ID
    //   Job save(Job job)                → Insert new or update existing
    //   void deleteById(Long id)         → Delete a job by ID
    //   long count()                     → Count all jobs
    //   boolean existsById(Long id)      → Check if a job exists
    //
    // Spring generates the SQL for all of these automatically.


    // =========================================================================
    // CUSTOM QUERY METHODS — Spring derives SQL from the method name!
    // =========================================================================

    /**
     * findByStatus — Find all jobs with a specific application status.
     *
     * Spring Data JPA reads the method name "findByStatus" and automatically
     * generates: SELECT * FROM jobs WHERE status = ?
     *
     * This is called "Derived Query Methods" — the method name IS the query.
     * No @Query annotation needed for simple conditions like this.
     *
     * Example usage:
     *   jobRepository.findByStatus("Applied")    → all applied jobs
     *   jobRepository.findByStatus("Rejected")   → all rejected jobs
     *
     * @param status The application status to filter by (e.g. "Applied", "Interview")
     * @return List of Job objects with that status (empty list if none found)
     */
    List<Job> findByStatus(String status);

    /**
     * findByCompanyNameContainingIgnoreCase — Search jobs by company name.
     *
     * Again, Spring reads the method name and generates:
     *   SELECT * FROM jobs WHERE LOWER(company_name) LIKE LOWER('%keyword%')
     *
     * "Containing" = SQL LIKE '%value%' (searches anywhere in the string)
     * "IgnoreCase" = case-insensitive match (Google = google = GOOGLE)
     *
     * Useful for a search bar feature later!
     *
     * @param keyword The search term to look for in company names
     * @return List of matching Job objects
     */
    List<Job> findByCompanyNameContainingIgnoreCase(String keyword);

    /**
     * findByStatusOrderByCreatedAtDesc — Get jobs by status, newest first.
     *
     * Combines filtering + sorting in one method name:
     *   SELECT * FROM jobs WHERE status = ? ORDER BY created_at DESC
     *
     * "OrderByCreatedAtDesc" = ORDER BY created_at DESC (newest first)
     *
     * @param status The application status to filter by
     * @return List of Jobs with that status, sorted newest to oldest
     */
    List<Job> findByStatusOrderByCreatedAtDesc(String status);

    /**
     * countByStatus — Count how many jobs have a given status.
     *
     * Generates: SELECT COUNT(*) FROM jobs WHERE status = ?
     *
     * Useful for a dashboard summary: "You have 5 Applied, 2 Interviews, 1 Offer"
     *
     * @param status The status to count
     * @return Number of jobs with that status
     */
    long countByStatus(String status);

    /**
     * findAllByOrderByCreatedAtDesc — Get ALL jobs sorted by newest first.
     *
     * Generates: SELECT * FROM jobs ORDER BY created_at DESC
     *
     * We'll use this as the default listing order in our REST API.
     *
     * @return All jobs, newest first
     */
    List<Job> findAllByOrderByCreatedAtDesc();

    /**
     * findJobsWithAiAnalysis — A custom JPQL query using @Query annotation.
     *
     * Sometimes the method name approach gets too long/complex.
     * @Query lets you write JPQL (Java Persistence Query Language).
     * JPQL looks like SQL but uses class/field names instead of table/column names:
     *   - "Job" (capital J) = the Java class, not the "jobs" DB table
     *   - "j.aiAnalysis"    = the Java field, not the "ai_analysis" column
     *
     * This query finds all jobs where AI analysis has been filled in.
     * We'll use this in Phase 3 after the AI agent populates the field.
     *
     * @return List of Jobs that have been analyzed by the AI
     */
    @Query("SELECT j FROM Job j WHERE j.aiAnalysis IS NOT NULL AND j.aiAnalysis != ''")
    List<Job> findJobsWithAiAnalysis();

    /**
     * searchJobs — Full search across both company name and job title.
     *
     * @Query with @Param lets us write more complex queries and bind named parameters.
     * :keyword is a named parameter — we bind it with @Param("keyword").
     *
     * Generates: SELECT * FROM jobs WHERE
     *   LOWER(company_name) LIKE '%keyword%' OR LOWER(job_title) LIKE '%keyword%'
     *
     * @param keyword The search term to look for in company name OR job title
     * @return List of matching Jobs
     */
    @Query("SELECT j FROM Job j WHERE " +
           "LOWER(j.companyName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(j.jobTitle) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<Job> searchJobs(@Param("keyword") String keyword);
}
