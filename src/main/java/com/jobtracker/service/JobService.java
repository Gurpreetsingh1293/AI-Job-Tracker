package com.jobtracker.service;

import com.jobtracker.model.Job;

import java.util.List;
import java.util.Optional;

/**
 * JobService — The service layer interface for Job operations.
 *
 * DESIGN PATTERN — Interface + Implementation (Strategy / Dependency Inversion):
 *   We define WHAT the service can do here (the contract),
 *   and HOW it does it in JobServiceImpl (the implementation).
 *
 * WHY use an interface here?
 *   1. SOLID — Dependency Inversion Principle (DIP):
 *      The Controller will depend on this interface, NOT on JobServiceImpl.
 *      This means you can swap the implementation without touching the controller.
 *
 *   2. Testability:
 *      In unit tests, you can create a "mock" version of this interface
 *      (a fake implementation) to test your controller in isolation,
 *      without hitting a real database.
 *
 *   3. Clarity:
 *      This file acts as documentation — anyone can read it and immediately
 *      understand ALL operations the service supports, without reading implementation details.
 *
 * Think of this interface as a "menu" — it lists what's available.
 * JobServiceImpl is the "kitchen" — it actually prepares the food.
 */
public interface JobService {

    /**
     * Create and save a new job application to the database.
     * @param job The Job object to save (id should be null — DB will generate it)
     * @return The saved Job with its auto-generated id populated
     */
    Job createJob(Job job);

    /**
     * Retrieve all job applications, sorted newest first.
     * @return List of all Jobs (empty list if none exist)
     */
    List<Job> getAllJobs();

    /**
     * Find a single job application by its unique ID.
     * @param id The database ID of the job
     * @return Optional<Job> — present if found, empty if not (avoids NullPointerException)
     */
    Optional<Job> getJobById(Long id);

    /**
     * Update an existing job application.
     * @param id  The ID of the job to update
     * @param job A Job object containing the new field values
     * @return The updated Job
     * @throws RuntimeException if no job with the given ID exists
     */
    Job updateJob(Long id, Job job);

    /**
     * Permanently delete a job application by ID.
     * @param id The ID of the job to delete
     * @throws RuntimeException if no job with the given ID exists
     */
    void deleteJob(Long id);

    /**
     * Filter job applications by their status.
     * @param status The status to filter by (e.g. "Applied", "Interview", "Offer")
     * @return List of Jobs with that status
     */
    List<Job> getJobsByStatus(String status);

    /**
     * Search jobs by keyword across company name and job title.
     * @param keyword The search term
     * @return List of matching Jobs
     */
    List<Job> searchJobs(String keyword);

    /**
     * Update only the AI analysis field of a job.
     * This will be called by our Spring Boot app when the Python AI agent
     * returns its analysis result (Phase 3).
     *
     * @param id         The ID of the job to update
     * @param aiAnalysis The analysis text returned by the AI agent
     * @return The updated Job with the AI analysis filled in
     */
    Job updateAiAnalysis(Long id, String aiAnalysis);
    /**
     * Triggers the AI analysis by calling the Python external service.
     *
     * @param id The ID of the job in the database
     * @param jobDescription The raw job posting text
     * @return The updated Job with the aiAnalysis field populated
     */
    Job triggerAiAnalysis(Long id, String jobDescription);
}
