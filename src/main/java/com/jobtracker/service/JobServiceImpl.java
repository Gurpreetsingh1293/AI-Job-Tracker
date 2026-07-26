package com.jobtracker.service;

import com.jobtracker.client.AiAgentClient;
import com.jobtracker.model.Job;
import com.jobtracker.repository.JobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * JobServiceImpl — The concrete implementation of JobService.
 *
 * This class contains the actual business logic for managing job applications.
 *
 * @Service tells Spring: "This is a service component — manage it as a Spring bean."
 *   Spring will create ONE instance of this class and share it across the app.
 *   This is the SINGLETON pattern — Spring handles it for us automatically.
 *
 * @Transactional (on the class) means every method in this class runs inside
 *   a database transaction. A transaction guarantees:
 *     - If everything succeeds → commit (save to DB permanently)
 *     - If anything fails → rollback (undo all changes, DB stays consistent)
 *   Think of it like "undo" for your database operations.
 *
 * SOLID Principles applied:
 *   - Single Responsibility: This class only handles Job business logic
 *   - Open/Closed: New features can extend this without modifying existing methods
 *   - Dependency Inversion: We inject JobRepository (an abstraction), not a concrete DB class
 */
@Service
@Transactional
public class JobServiceImpl implements JobService {

    /**
     * Logger — Used to print messages to the console/log file.
     * SLF4J is a logging facade — it works with any logging library (Logback, Log4j).
     * Spring Boot includes Logback by default, so this just works.
     *
     * Why log? So you can see what's happening inside the app without a debugger.
     * Use logger.info() for normal events, logger.error() for problems.
     */
    private static final Logger logger = LoggerFactory.getLogger(JobServiceImpl.class);

    /**
     * JobRepository — Our data access layer, injected by Spring.
     *
     * DEPENDENCY INJECTION (DI) — Constructor Injection pattern:
     *   We declare the dependency as a final field and receive it via the constructor.
     *   Spring automatically provides the JobRepository instance when creating this service.
     *
     * Why constructor injection (not @Autowired on the field)?
     *   - 'final' guarantees the dependency is never null after construction
     *   - Easier to test: you can pass a mock repository in unit tests
     *   - Preferred by Spring's own team and Java best practices
     */
    private final JobRepository jobRepository;
    private final AiAgentClient aiAgentClient;

    /**
     * Constructor — Spring calls this automatically and injects dependencies.
     */
    public JobServiceImpl(JobRepository jobRepository, AiAgentClient aiAgentClient) {
        this.jobRepository = jobRepository;
        this.aiAgentClient = aiAgentClient;
    }


    // =========================================================================
    // CREATE
    // =========================================================================

    /**
     * createJob — Saves a new job application to the database.
     *
     * Business rules applied here:
     *   - Set a default status if none provided (defensive coding)
     *   - Log the creation event for audit/debugging
     *
     * @param job The job to save. The ID should be null (DB generates it).
     * @return The persisted Job with its auto-generated ID filled in.
     */
    @Override
    public Job createJob(Job job) {
        // Business rule: if no status provided, default to "Applied"
        // This prevents a null status from violating our DB constraint
        if (job.getStatus() == null || job.getStatus().isBlank()) {
            job.setStatus("Applied");
        }

        // repository.save() performs an INSERT because id is null
        Job savedJob = jobRepository.save(job);

        // Log at INFO level — visible in normal operation
        logger.info("Created new job application: id={}, company={}, title={}",
                savedJob.getId(), savedJob.getCompanyName(), savedJob.getJobTitle());

        return savedJob;
    }


    // =========================================================================
    // READ
    // =========================================================================

    /**
     * getAllJobs — Retrieves all job applications, newest first.
     *
     * @Transactional(readOnly = true) is a performance optimization:
     *   It tells Hibernate "I'm only reading data, not changing it."
     *   Hibernate can then skip dirty-checking (tracking changes), which is faster.
     */
    @Override
    @Transactional(readOnly = true)
    public List<Job> getAllJobs() {
        logger.debug("Fetching all job applications");
        // Uses our custom repository method that adds ORDER BY created_at DESC
        return jobRepository.findAllByOrderByCreatedAtDesc();
    }

    /**
     * getJobById — Finds a single job by its ID.
     *
     * Returns Optional<Job> instead of Job directly.
     *
     * WHY Optional?
     *   If we returned Job directly and the ID doesn't exist,
     *   we'd return null — which causes NullPointerException (the most common Java bug).
     *   Optional forces the caller to explicitly handle "not found" case.
     *   It's like a box that may or may not contain a Job.
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<Job> getJobById(Long id) {
        logger.debug("Fetching job with id={}", id);
        // JpaRepository.findById() already returns Optional<Job>
        return jobRepository.findById(id);
    }


    // =========================================================================
    // UPDATE
    // =========================================================================

    /**
     * updateJob — Updates all fields of an existing job application.
     *
     * Design decision: We fetch the existing record first, then update
     * individual fields. This approach:
     *   1. Validates the job exists (throws meaningful error if not)
     *   2. Only updates fields the caller provides (null-safe updates)
     *   3. Preserves auto-managed fields like createdAt (never overwritten)
     *
     * @param id  The ID of the job to update
     * @param job Object containing the new values
     * @return The updated, saved Job
     */
    @Override
    public Job updateJob(Long id, Job job) {
        // Find the existing job — orElseThrow() throws an exception if not found
        // This is cleaner than a null check and gives a clear error message
        Job existingJob = jobRepository.findById(id)
                .orElseThrow(() -> {
                    logger.error("Attempted to update non-existent job with id={}", id);
                    return new RuntimeException("Job not found with id: " + id);
                });

        // Update only the fields that were provided (null-safe updates)
        // We check for null so a partial update doesn't wipe existing data
        if (job.getCompanyName() != null) existingJob.setCompanyName(job.getCompanyName());
        if (job.getJobTitle() != null)    existingJob.setJobTitle(job.getJobTitle());
        if (job.getStatus() != null)      existingJob.setStatus(job.getStatus());
        if (job.getNotes() != null)       existingJob.setNotes(job.getNotes());
        if (job.getJobDescriptionUrl() != null) existingJob.setJobDescriptionUrl(job.getJobDescriptionUrl());
        if (job.getAppliedDate() != null) existingJob.setAppliedDate(job.getAppliedDate());

        // save() performs UPDATE (because existingJob already has an ID)
        // @UpdateTimestamp on the entity will automatically refresh updatedAt
        Job updatedJob = jobRepository.save(existingJob);

        logger.info("Updated job id={} — new status={}", id, updatedJob.getStatus());
        return updatedJob;
    }

    /**
     * updateAiAnalysis — Updates ONLY the AI analysis field.
     *
     * This is a targeted update method used in Phase 3 when our Python agent
     * returns its result. We use a dedicated method (not the generic updateJob)
     * because:
     *   1. It's a distinct operation with its own purpose
     *   2. It keeps the AI integration concern isolated here
     *   3. Follows Interface Segregation — specific methods for specific needs
     */
    @Override
    public Job updateAiAnalysis(Long id, String aiAnalysis) {
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Job not found with id: " + id));

        job.setAiAnalysis(aiAnalysis);
        Job savedJob = jobRepository.save(job);

        logger.info("AI analysis saved for job id={}", id);
        return savedJob;
    }

    /**
     * triggerAiAnalysis — Orchestrates the full AI analysis workflow.
     * 1. Validates the job exists
     * 2. Calls the external Python AI agent (via AiAgentClient)
     * 3. Saves the resulting JSON into the database
     */
    @Override
    public Job triggerAiAnalysis(Long id, String jobDescription) {
        // 1. Verify job exists before calling the AI
        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Job not found with id: " + id));

        // 2. Call the Python AI agent
        String analysisJson = aiAgentClient.analyzeJobDescription(jobDescription, id);

        // 3. Save the result
        job.setAiAnalysis(analysisJson);
        Job savedJob = jobRepository.save(job);
        
        logger.info("Triggered AI analysis and updated DB for job id={}", id);
        return savedJob;
    }


    // =========================================================================
    // DELETE
    // =========================================================================

    /**
     * deleteJob — Permanently removes a job application from the database.
     *
     * We verify the job exists before deleting to give a meaningful error.
     * Without this check, deleteById() on a missing ID silently does nothing.
     */
    @Override
    public void deleteJob(Long id) {
        // Verify existence first — throws exception with clear message if not found
        if (!jobRepository.existsById(id)) {
            logger.error("Attempted to delete non-existent job with id={}", id);
            throw new RuntimeException("Job not found with id: " + id);
        }

        jobRepository.deleteById(id);
        logger.info("Deleted job with id={}", id);
    }


    // =========================================================================
    // FILTER / SEARCH
    // =========================================================================

    /**
     * getJobsByStatus — Returns all jobs filtered by application status.
     */
    @Override
    @Transactional(readOnly = true)
    public List<Job> getJobsByStatus(String status) {
        logger.debug("Fetching jobs with status={}", status);
        return jobRepository.findByStatus(status);
    }

    /**
     * searchJobs — Full-text search across company name and job title.
     *
     * Business rule: trim the keyword to avoid accidental whitespace issues.
     */
    @Override
    @Transactional(readOnly = true)
    public List<Job> searchJobs(String keyword) {
        // Trim whitespace from the search term before passing to the repository
        String trimmedKeyword = keyword != null ? keyword.trim() : "";
        logger.debug("Searching jobs with keyword='{}'", trimmedKeyword);
        return jobRepository.searchJobs(trimmedKeyword);
    }
}
