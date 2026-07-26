# main.py — FastAPI Application Entry Point
#
# This is the "front door" of our Python AI agent — just like
# JobController.java is the front door of our Spring Boot app.
#
# WHAT IS FastAPI?
#   FastAPI is a modern Python web framework. Key features:
#   - Extremely fast (built on async Python)
#   - Auto-generates API docs at /docs (Swagger UI) — no extra work needed!
#   - Uses Python type hints to validate request/response data automatically
#   - Very similar in concept to Spring Boot REST controllers
#
# HOW TO RUN:
#   python -m uvicorn main:app --reload --port 8001
#     main   = this file (main.py)
#     app    = the FastAPI instance created below
#     --reload = auto-restart when you save changes (like Spring DevTools)
#     --port 8001 = use port 8001 (Spring Boot uses 8080)

import logging
import os
from typing import Optional

from dotenv import load_dotenv
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

from agent.graph import analyze_job_description

# Load .env file variables into the environment FIRST
# (must happen before anything reads os.getenv)
load_dotenv()

# =============================================================================
# LOGGING SETUP
# =============================================================================
# Same concept as SLF4J/Logback in our Java app.
# basicConfig sets the format and minimum level for all log messages.
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s — %(name)s — %(levelname)s — %(message)s"
)
logger = logging.getLogger(__name__)


# =============================================================================
# FASTAPI APP INSTANCE
# =============================================================================
# This is the equivalent of @SpringBootApplication in Java.
# The 'app' object is what uvicorn runs.
#
# The metadata here (title, description, version) appears in the
# auto-generated /docs page — makes it look professional!

app = FastAPI(
    title="Job Tracker AI Agent",
    description="""
    AI-powered job description analyzer using Google Gemini + LangGraph.
    
    Submit a job description and get back:
    - Required and nice-to-have skills
    - Application tips
    - Difficulty assessment
    - Red flags to watch out for
    - Recommended action (Apply Now / Skip / etc.)
    """,
    version="1.0.0",
    docs_url="/docs",      # Swagger UI at http://localhost:8001/docs
    redoc_url="/redoc",    # Alternative docs at http://localhost:8001/redoc
)


# =============================================================================
# CORS MIDDLEWARE
# =============================================================================
# Same concept as @CrossOrigin in our Java controller.
# Allows our Spring Boot app (port 8080) and HTML frontend to call this API.
#
# MIDDLEWARE = code that runs on every request/response, before your handler.
# Think of it as a filter that wraps all endpoints.

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],          # Allow all origins (restrict in production)
    allow_credentials=True,
    allow_methods=["*"],          # Allow GET, POST, PUT, DELETE, etc.
    allow_headers=["*"],          # Allow all headers
)


# =============================================================================
# PYDANTIC MODELS — Request & Response Schemas
# =============================================================================
# Pydantic models are Python's equivalent of Java request/response classes.
#
# In Java Spring Boot:
#   public class Job { private String companyName; ... }
#   + Jackson auto-converts JSON to/from Job
#
# In FastAPI + Pydantic:
#   class AnalyzeRequest(BaseModel): job_description: str
#   + FastAPI auto-validates JSON to/from the model
#
# Benefits:
#   - Automatic validation (missing fields = 422 error with a clear message)
#   - Auto-generated docs showing the exact request format
#   - Type safety in Python

class AnalyzeRequest(BaseModel):
    """
    The request body for the /analyze endpoint.

    Field() lets us add metadata like description and example values.
    These show up in the /docs page, making the API self-documenting.
    """
    job_description: str = Field(
        ...,                # ... means this field is REQUIRED (no default)
        min_length=10,      # Reduced to 10 for easier testing!
        max_length=10000,   # Reject unreasonably large inputs
        description="The full text of the job posting to analyze",
        examples=["We are looking for a Senior Java Developer with 5+ years experience in Spring Boot..."]
    )
    job_id: Optional[int] = Field(
        default=None,
        description="Optional: The Job ID from the Spring Boot database. "
                    "If provided, the analysis result can be saved back to the DB."
    )


class AnalyzeResponse(BaseModel):
    """
    The response body returned by the /analyze endpoint.
    Mirrors our Java ApiResponse pattern — consistent shape every time.
    """
    success: bool = Field(description="Whether the analysis completed successfully")
    message: str = Field(description="Human-readable status message")
    job_id: Optional[int] = Field(default=None, description="The Job ID if provided in the request")
    analysis: Optional[dict] = Field(default=None, description="The full analysis result from Gemini")
    error: Optional[str] = Field(default=None, description="Error details if success is False")


class HealthResponse(BaseModel):
    """Response for the health check endpoint."""
    status: str
    service: str
    model: str


# =============================================================================
# ENDPOINTS
# =============================================================================

@app.get("/", tags=["General"])
def root():
    """
    Root endpoint — confirms the service is running.
    Open http://localhost:8001/ to see this.
    """
    return {
        "service": "Job Tracker AI Agent",
        "status": "running",
        "docs": "http://localhost:8001/docs"
    }


@app.get("/health", response_model=HealthResponse, tags=["General"])
def health_check():
    """
    Health check endpoint — used by Spring Boot to verify this service is alive.

    In Phase 3, Spring Boot will call this before sending a job description.
    If this returns an error, Spring Boot knows the AI agent is down.

    This is a standard microservices pattern — every service exposes /health.
    """
    return HealthResponse(
        status="healthy",
        service="job-tracker-ai-agent",
        model=os.getenv("GEMINI_MODEL", "gemini-1.5-flash")
    )


@app.post("/analyze", response_model=AnalyzeResponse, tags=["AI Analysis"])
def analyze_job(request: AnalyzeRequest):
    """
    MAIN ENDPOINT — Analyzes a job description using Gemini AI via LangGraph.

    This is what Spring Boot (Phase 3) will call when the user clicks
    "Analyze" on the frontend.

    Flow:
      1. FastAPI validates the request body against AnalyzeRequest schema
      2. We call analyze_job_description() — our LangGraph workflow
      3. LangGraph runs two nodes: Gemini call → JSON parsing
      4. We return the structured analysis as AnalyzeResponse JSON

    Raises:
        HTTPException 500: If Gemini API call fails (network error, bad API key, etc.)
    """
    logger.info(
        "POST /analyze — job_id=%s, description_length=%d",
        request.job_id,
        len(request.job_description)
    )

    try:
        # Run the LangGraph workflow — this is the main AI work
        result = analyze_job_description(request.job_description)

        # Check if LangGraph reported an internal error
        if result.get("error"):
            logger.error("Analysis returned error: %s", result["error"])
            return AnalyzeResponse(
                success=False,
                message="Analysis completed with errors",
                job_id=request.job_id,
                analysis=result.get("analysis"),
                error=result["error"]
            )

        logger.info("Analysis completed successfully for job_id=%s", request.job_id)
        return AnalyzeResponse(
            success=True,
            message="Job description analyzed successfully",
            job_id=request.job_id,
            analysis=result["analysis"],
            error=None
        )

    except ValueError as e:
        # ValueError is raised by _create_llm() if API key is missing
        # This is a configuration error — user needs to fix their .env file
        logger.error("Configuration error: %s", str(e))
        raise HTTPException(
            status_code=500,
            detail=f"Configuration error: {str(e)}"
        )
    except Exception as e:
        # Unexpected error — log it and return 500
        logger.error("Unexpected error during analysis: %s", str(e))
        raise HTTPException(
            status_code=500,
            detail=f"Internal error: {str(e)}"
        )


# =============================================================================
# DEV SERVER ENTRY POINT
# =============================================================================
# This block runs only when you execute: python main.py directly.
# When uvicorn runs it (python -m uvicorn main:app), this block is skipped.
#
# We keep both options:
#   python main.py                          → quick dev run
#   python -m uvicorn main:app --reload     → dev run with auto-reload

if __name__ == "__main__":
    import uvicorn
    port = int(os.getenv("AI_AGENT_PORT", "8001"))
    logger.info("Starting AI Agent on port %d", port)
    uvicorn.run(
        "main:app",
        host="0.0.0.0",   # Listen on all network interfaces
        port=port,
        reload=True        # Auto-restart on file changes
    )
