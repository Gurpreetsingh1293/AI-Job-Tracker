package com.jobtracker.controller;

import com.jobtracker.model.Job;
import com.jobtracker.service.JobService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

/**
 * JobController — The REST API layer. The "front door" of our application.
 *
 * This class maps HTTP requests (URLs + methods) to Java methods.
 * It is intentionally THIN — it does not contain business logic.
 * Its only job: receive request → call service → return response.
 *
 * DESIGN PATTERN — MVC (Model-View-Controller):
 * This is the Controller. It delegates all real work to JobService.
 * Keeping controllers thin means: if your business logic changes,
 * you change the service — the controller stays untouched.
 *
 * KEY ANNOTATIONS:
 *
 * @RestController = @Controller + @ResponseBody
 * @Controller → marks this as a Spring MVC component
 * @ResponseBody → automatically converts return values to JSON
 *               (Jackson library does this — it's included via
 *               spring-boot-starter-web)
 *
 *               @RequestMapping("/api/jobs")
 *               All endpoints in this controller are prefixed with /api/jobs
 *               Example: the method mapped to "/" becomes
 *               http://localhost:8080/api/jobs
 *
 * @CrossOrigin(origins = "*")
 *                      Allows the frontend (HTML page) to call this API even if
 *                      it's served
 *                      from a different port. Without this, browsers block the
 *                      request for security.
 *                      (CORS = Cross-Origin Resource Sharing — a browser
 *                      security policy)
 *                      "*" = allow all origins. We'll restrict this in
 *                      production.
 */
@RestController
@RequestMapping("/api/jobs")
@CrossOrigin(origins = "*")
public class JobController {

    private static final Logger logger = LoggerFactory.getLogger(JobController.class);

    /**
     * JobService — injected via constructor (Dependency Injection).
     * Note: we depend on the INTERFACE JobService, not JobServiceImpl.
     * This is the Dependency Inversion Principle — depend on abstractions.
     */
    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    // =========================================================================
    // CREATE — POST /api/jobs
    // =========================================================================

    /**
     * createJob — Creates a new job application.
     *
     * @PostMapping — handles HTTP POST requests to /api/jobs
     *
     * @RequestBody Job job
     *              Spring reads the JSON from the request body and converts it to a
     *              Job object.
     *              Example request body:
     *              {
     *              "companyName": "Google",
     *              "jobTitle": "Software Engineer",
     *              "status": "Applied"
     *              }
     *
     *              ResponseEntity<ApiResponse<Job>>
     *              ResponseEntity lets us control the HTTP status code (201
     *              Created, 400 Bad Request, etc.)
     *              We wrap it in our ApiResponse for consistent shape.
     *
     *              HTTP 201 Created — the correct status for a successful resource
     *              creation.
     *              (Many APIs return 200 OK for everything, but 201 is semantically
     *              more correct.)
     */
    @PostMapping
    public ResponseEntity<ApiResponse<Job>> createJob(@RequestBody Job job) {
        logger.info("POST /api/jobs — creating job for company: {}", job.getCompanyName());

        // Basic validation — check required fields before hitting the service
        if (job.getCompanyName() == null || job.getCompanyName().isBlank()) {
            return ResponseEntity
                    .badRequest() // HTTP 400
                    .body(ApiResponse.error("Company name is required"));
        }
        if (job.getJobTitle() == null || job.getJobTitle().isBlank()) {
            return ResponseEntity
                    .badRequest()
                    .body(ApiResponse.error("Job title is required"));
        }

        Job savedJob = jobService.createJob(job);
        return ResponseEntity
                .status(HttpStatus.CREATED) // HTTP 201
                .body(ApiResponse.success("Job application created successfully", savedJob));
    }

    // =========================================================================
    // READ ALL — GET /api/jobs
    // =========================================================================

    /**
     * getAllJobs — Returns all job applications, newest first.
     *
     * @GetMapping — handles HTTP GET requests to /api/jobs
     *
     * @RequestParam(required = false) String status
     *                        Optional query parameter. If provided, filters by
     *                        status.
     *                        Example: GET /api/jobs?status=Applied
     *                        If not provided (null), returns all jobs.
     *                        This makes one endpoint do double duty — list all OR
     *                        filter by status.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<Job>>> getAllJobs(
            @RequestParam(required = false) String status) {

        List<Job> jobs;

        if (status != null && !status.isBlank()) {
            // Filter mode: GET /api/jobs?status=Applied
            logger.info("GET /api/jobs?status={}", status);
            jobs = jobService.getJobsByStatus(status);
            return ResponseEntity.ok(
                    ApiResponse.success("Jobs with status '" + status + "' retrieved", jobs));
        } else {
            // List all mode: GET /api/jobs
            logger.info("GET /api/jobs — fetching all");
            jobs = jobService.getAllJobs();
            return ResponseEntity.ok(
                    ApiResponse.success("All jobs retrieved successfully", jobs));
        }
    }

    // =========================================================================
    // READ ONE — GET /api/jobs/{id}
    // =========================================================================

    /**
     * getJobById — Returns a single job by its ID.
     *
     * @GetMapping("/{id}") — handles GET /api/jobs/1, GET /api/jobs/42, etc.
     *
     * @PathVariable Long id
     *               Extracts the {id} from the URL path and binds it to the 'id'
     *               parameter.
     *               Example: GET /api/jobs/5 → id = 5
     *
     *               We handle the Optional<Job> return here:
     *               - If present → 200 OK with the job
     *               - If empty → 404 Not Found with error message
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Job>> getJobById(@PathVariable Long id) {
        logger.info("GET /api/jobs/{}", id);

        Optional<Job> jobOptional = jobService.getJobById(id);

        // Pattern: map Optional to different responses
        return jobOptional
                .map(job -> ResponseEntity.ok(
                        ApiResponse.success("Job retrieved successfully", job)))
                .orElse(ResponseEntity
                        .status(HttpStatus.NOT_FOUND) // HTTP 404
                        .body(ApiResponse.error("Job not found with id: " + id)));
    }

    // =========================================================================
    // UPDATE — PUT /api/jobs/{id}
    // =========================================================================

    /**
     * updateJob — Updates an existing job application.
     *
     * @PutMapping("/{id}") — handles PUT /api/jobs/1
     *
     * PUT vs PATCH:
     * PUT = replace the whole resource (we do null-safe partial updates in service)
     * PATCH = partial update (for simplicity, we use PUT here)
     *
     * Send only the fields you want to change in the request body:
     * {
     * "status": "Interview Scheduled"
     * }
     */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Job>> updateJob(
            @PathVariable Long id,
            @RequestBody Job job) {

        logger.info("PUT /api/jobs/{} — updating job", id);

        try {
            Job updatedJob = jobService.updateJob(id, job);
            return ResponseEntity.ok(
                    ApiResponse.success("Job updated successfully", updatedJob));
        } catch (RuntimeException e) {
            // Service throws RuntimeException if job ID not found
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    // =========================================================================
    // DELETE — DELETE /api/jobs/{id}
    // =========================================================================

    /**
     * deleteJob — Permanently deletes a job application.
     *
     * @DeleteMapping("/{id}") — handles DELETE /api/jobs/1
     *
     * Returns 200 OK with a success message (no data — job is gone).
     * Returns 404 Not Found if the ID doesn't exist.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteJob(@PathVariable Long id) {
        logger.info("DELETE /api/jobs/{}", id);

        try {
            jobService.deleteJob(id);
            return ResponseEntity.ok(
                    ApiResponse.success("Job deleted successfully"));
        } catch (RuntimeException e) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error(e.getMessage()));
        }
    }
        // =========================================================================
    // TRIGGER AI ANALYSIS — POST /api/jobs/{id}/analyze
    // =========================================================================

    /**
     * triggerAiAnalysis — Sends a job description to the AI agent and saves the result.
     *
     * This is the endpoint the frontend will call when the user pastes a job
     * description and clicks "Analyze".
     *
     * @param id      The ID of the job to analyze
     * @param request Contains the raw job description text from the frontend
     * @return The updated Job including the AI's analysis
     */
    @PostMapping("/{id}/analyze")
    public ResponseEntity<ApiResponse<Job>> triggerAiAnalysis(
            @PathVariable Long id,
            @RequestBody AnalyzeJobRequest request) {

        logger.info("POST /api/jobs/{}/analyze — triggering AI analysis", id);

        if (request.getJobDescription() == null || request.getJobDescription().isBlank()) {
            return ResponseEntity
                    .badRequest()
                    .body(ApiResponse.error("Job description cannot be empty"));
        }

        try {
            // Service handles the heavy lifting: DB lookup, Python API call, and DB save
            Job updatedJob = jobService.triggerAiAnalysis(id, request.getJobDescription());
            return ResponseEntity.ok(
                    ApiResponse.success("AI analysis completed and saved", updatedJob));
        } catch (RuntimeException e) {
            // This catches both "Job not found" and our custom AI agent failure messages
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    // =========================================================================
    // SEARCH — GET /api/jobs/search?keyword=google
    // =========================================================================

    /**
     * searchJobs — Searches jobs by keyword in company name or job title.
     *
     * @GetMapping("/search") — handles GET /api/jobs/search?keyword=google
     *
     * @RequestParam String keyword
     *               Required query parameter.
     *               Example: GET /api/jobs/search?keyword=google
     *               → finds "Google", "Google LLC", "Junior Developer at Google"
     */
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<Job>>> searchJobs(
            @RequestParam String keyword) {

        logger.info("GET /api/jobs/search?keyword={}", keyword);

        if (keyword == null || keyword.isBlank()) {
            return ResponseEntity
                    .badRequest()
                    .body(ApiResponse.error("Search keyword cannot be empty"));
        }

        List<Job> results = jobService.searchJobs(keyword);
        return ResponseEntity.ok(
                ApiResponse.success(
                        "Found " + results.size() + " job(s) matching '" + keyword + "'",
                        results));
    }

    // =========================================================================
    // UPDATE AI ANALYSIS — PUT /api/jobs/{id}/ai-analysis
    // =========================================================================

    /**
     * updateAiAnalysis — Stores the AI agent's analysis for a specific job.
     *
     * This endpoint will be called in Phase 3 when our Spring Boot app
     * receives the result from the Python AI agent and wants to save it.
     *
     * @RequestBody String aiAnalysis
     *              The raw analysis text returned by the AI agent.
     *              We use a simple String body here (not a JSON object) for
     *              simplicity.
     *              The Content-Type header must be: application/json
     *              Body example: "This role requires strong Java skills and system
     *              design..."
     */
    @PutMapping("/{id}/ai-analysis")
    public ResponseEntity<ApiResponse<Job>> updateAiAnalysis(
            @PathVariable Long id,
            @RequestBody String aiAnalysis) {

        logger.info("PUT /api/jobs/{}/ai-analysis — saving AI analysis", id);

        try {
            Job updatedJob = jobService.updateAiAnalysis(id, aiAnalysis);
            return ResponseEntity.ok(
                    ApiResponse.success("AI analysis saved successfully", updatedJob));
        } catch (RuntimeException e) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error(e.getMessage()));
        }
    }
}
