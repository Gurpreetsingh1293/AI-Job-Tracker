package com.jobtracker.controller;

/**
 * AnalyzeJobRequest — A simple DTO (Data Transfer Object).
 *
 * DESIGN PATTERN — DTO:
 *   Instead of passing raw Maps or Strings, we create a class that exactly
 *   matches the JSON we expect from the frontend.
 *
 * Expected JSON:
 * {
 *   "jobDescription": "Looking for a Java developer..."
 * }
 */
public class AnalyzeJobRequest {
    
    private String jobDescription;

    // Constructors
    public AnalyzeJobRequest() {}
    
    public AnalyzeJobRequest(String jobDescription) {
        this.jobDescription = jobDescription;
    }

    // Getters and Setters (required by Jackson for JSON parsing)
    public String getJobDescription() {
        return jobDescription;
    }

    public void setJobDescription(String jobDescription) {
        this.jobDescription = jobDescription;
    }
}
