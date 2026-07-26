package com.jobtracker.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * AiAgentClient — The integration layer for our Python AI Agent.
 *
 * DESIGN PATTERN — Gateway / Integration Client:
 * This class is solely responsible for communicating with the external Python
 * API.
 * It encapsulates all the HTTP details (URLs, headers, JSON serialization).
 * The rest of the Java application just calls 'analyzeJobDescription(text)'
 * and doesn't need to know anything about HTTP or ports.
 *
 * @Component tells Spring to manage this class as a bean, so we can
 *            inject it into our controllers or services.
 */
@Component
public class AiAgentClient {

    private static final Logger logger = LoggerFactory.getLogger(AiAgentClient.class);

    // RestClient is Spring Boot 3.2+'s modern, fluent API for making HTTP requests.
    private final RestClient restClient;

    // We can inject the Python agent URL from application.properties
    // If not found in properties, defaults to http://localhost:8001
    @Value("${ai.agent.url:http://localhost:8001}")
    private String aiAgentUrl;

    /**
     * Constructor — Initializes the RestClient using Spring's auto-configured
     * builder.
     */
    public AiAgentClient(RestClient.Builder restClientBuilder) {
        // Using the injected builder ensures we have the correct Jackson message
        // converters
        // and HTTP client factories configured by Spring Boot.
        this.restClient = restClientBuilder.build();
    }

    /**
     * Sends the job description to the Python agent for analysis.
     *
     * @param jobDescription The raw text of the job posting
     * @param jobId          The ID of the job in our database (optional, for
     *                       logging)
     * @return The analysis result as a JSON String, or an error message if it fails
     */
    public String analyzeJobDescription(String jobDescription, Long jobId) {
        String targetUrl = aiAgentUrl + "/analyze";
        logger.info("Sending job {} to AI agent at {}", jobId, targetUrl);

        try {
            // Build the JSON request body
            // We use a Java Record which Jackson easily converts to JSON matching
            // the FastAPI 'AnalyzeRequest' Pydantic model:
            // { "job_description": "...", "job_id": 1 }
            AnalyzeRequest requestBody = new AnalyzeRequest(
                    jobDescription,
                    jobId != null ? jobId : 0);

            // Make the POST request
            String response = restClient.post()
                    .uri(targetUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    // Retrieve the response body as a raw JSON String
                    .retrieve()
                    .body(String.class);

            logger.info("Received successful response from AI agent for job {}", jobId);
            return response;

        } catch (Exception e) {
            // If the Python server is down, or returns a 500/400 error,
            // RestClient throws an exception. We catch it here so our Java app doesn't
            // crash.
            logger.error("Failed to connect to AI agent for job {}: {}", jobId, e.getMessage());

            // Return a safe fallback JSON string
            return """
                    {
                      "success": false,
                      "error": "Failed to reach AI agent. Please check if the Python server is running."
                    }
                    """;
        }
    }

    /**
     * DTO for sending the request to the Python AI agent.
     */
    private record AnalyzeRequest(String job_description, Long job_id) {
    }
}
