package com.jobtracker.controller;

/**
 * ApiResponse — A generic wrapper for all API responses.
 *
 * DESIGN PATTERN — Wrapper / Value Object:
 *   Instead of returning raw data or raw error strings, every API endpoint
 *   returns this consistent structure. This way, the frontend always knows
 *   exactly what shape of data to expect.
 *
 * Every response from our API looks like this JSON:
 * {
 *   "success": true,
 *   "message": "Job created successfully",
 *   "data": { ...the actual job object... }
 * }
 *
 * Or on failure:
 * {
 *   "success": false,
 *   "message": "Job not found with id: 99",
 *   "data": null
 * }
 *
 * WHY do this?
 *   Without this wrapper, a success returns a Job object and a failure returns
 *   an error string — completely different shapes. The frontend has to guess.
 *   With this wrapper, the shape is ALWAYS the same. Clean and predictable.
 *
 * Generic Type <T>:
 *   The <T> means this class works with ANY data type.
 *   ApiResponse<Job>      → data field holds a Job
 *   ApiResponse<List<Job>> → data field holds a list of Jobs
 *   This avoids writing a separate response class for every endpoint.
 */
public class ApiResponse<T> {

    /** Whether the operation succeeded */
    private boolean success;

    /** Human-readable message describing what happened */
    private String message;

    /** The actual response payload — could be a Job, List<Job>, or null on error */
    private T data;

    // =========================================================================
    // CONSTRUCTORS
    // =========================================================================

    /**
     * Full constructor — used internally by the static factory methods below.
     */
    public ApiResponse(boolean success, String message, T data) {
        this.success = success;
        this.message = message;
        this.data = data;
    }

    // =========================================================================
    // STATIC FACTORY METHODS — convenient ways to create responses
    // =========================================================================
    // Factory Method Pattern: instead of calling 'new ApiResponse(true, msg, data)'
    // everywhere, we use descriptive method names that make the code self-documenting.

    /**
     * Creates a success response with data.
     * Usage: ApiResponse.success("Job created", savedJob)
     */
    public static <T> ApiResponse<T> success(String message, T data) {
        return new ApiResponse<>(true, message, data);
    }

    /**
     * Creates a success response without data (e.g. for delete operations).
     * Usage: ApiResponse.success("Job deleted successfully")
     */
    public static <T> ApiResponse<T> success(String message) {
        return new ApiResponse<>(true, message, null);
    }

    /**
     * Creates an error response.
     * Usage: ApiResponse.error("Job not found with id: 99")
     */
    public static <T> ApiResponse<T> error(String message) {
        return new ApiResponse<>(false, message, null);
    }

    // =========================================================================
    // GETTERS — Jackson (JSON library) uses these to serialize to JSON
    // =========================================================================

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    public T getData() { return data; }
}
