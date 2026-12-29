# AI Job Tracker

An open-source, full-stack job application tracker paired with a Python AI agent that analyzes job descriptions and surfaces required skills, application tips, difficulty ratings, red flags, and recommended actions.

![AI Job Tracker Preview](assets/screenshot.svg)

> **Note:** `assets/screenshot.svg` is currently a placeholder. Pull requests with a real screenshot (`assets/screenshot.png`) are welcome!

## Features

- **Job Application CRUD**: Create, view, update, and delete job applications with company name, title, status, URL, notes, and timestamps via a Spring Boot REST API.
- **Status Filtering & Search API**: Filter applications by status (`GET /api/jobs?status=...`) and search across company name and job title (`GET /api/jobs/search?keyword=...`).
- **AI Job Description Analysis**: Send a job posting to the FastAPI + LangGraph microservice to get structured JSON feedback:
  - Job summary & experience level
  - Required & nice-to-have skills
  - Key responsibilities & company culture hints
  - Application tips & red flags
  - Match difficulty rating & recommended action (`Apply Now`, `Apply with Preparation`, `Research More`, `Skip`)
- **Modern Web Dashboard**: Responsive dark-theme frontend built with vanilla HTML, CSS, and JavaScript served directly from Spring Boot.
- **Auto-Generated API Docs**: Interactive Swagger UI (`/docs`) and ReDoc (`/redoc`) for the Python AI agent.

## Architecture

```mermaid
flowchart LR
    Browser["Web UI (HTML / CSS / JS)"] -->|REST JSON :8080| Spring["Spring Boot API (Java 21)"]
    Spring -->|JPA / Hibernate| H2["H2 In-Memory DB"]
    Spring -->|HTTP POST /analyze :8001| FastAPI["FastAPI AI Agent (Python)"]
    FastAPI --> LangGraph["LangGraph Workflow"]
    LangGraph --> LLM["Groq LLM (Llama 3.1)"]
```

## Tech Stack

| Layer | Technology |
| --- | --- |
| Backend API | Java 21, Spring Boot 3.2.5, Spring Web, Spring Data JPA |
| Database | H2 (in-memory for local development) |
| AI Microservice | Python 3.10+, FastAPI, Uvicorn, Pydantic v2 |
| AI Workflow | LangGraph, LangChain, Groq (`ChatGroq` — `llama-3.1-8b-instant`) |
| Frontend | HTML5, CSS3, Vanilla JavaScript |
| Build Tool | Maven 3.9+ |

> **LLM Provider Note:** The AI workflow in `ai-agent/agent/graph.py` currently uses **Groq** (`GROQ_API_KEY`). Some legacy comments, `/health` metadata, and UI labels still mention Google Gemini — see the open issues to help clean this up!

## Prerequisites

- **Java 21** (JDK)
- **Maven 3.9+**
- **Python 3.10+** and `pip`
- A free **[Groq API key](https://console.groq.com)**

## Quick Start

You need to run **two services** locally: the Python AI agent (`:8001`) and the Spring Boot backend (`:8080`).

### 1. Clone the repository

```bash
git clone https://github.com/Gurpreetsingh1293/AI-Job-Tracker.git
cd AI-Job-Tracker
```

### 2. Start the Python AI Agent (`http://127.0.0.1:8001`)

```bash
cd ai-agent
python -m venv .venv

# Windows (PowerShell)
.\.venv\Scripts\Activate.ps1
# macOS / Linux
source .venv/bin/activate

pip install -r requirements.txt
cp .env.example .env
```

Edit `ai-agent/.env` and set your `GROQ_API_KEY`:

```env
GROQ_API_KEY=your_groq_api_key_here
GROQ_MODEL=llama-3.1-8b-instant
AI_AGENT_PORT=8001
```

Then start the FastAPI server:

```bash
python -m uvicorn main:app --reload --port 8001
```

Verify it is running:
- Health check: http://127.0.0.1:8001/health
- Swagger UI: http://127.0.0.1:8001/docs

### 3. Start the Spring Boot App (`http://localhost:8080`)

In a second terminal from the repository root:

```bash
mvn spring-boot:run
```

Then open:
- Web Dashboard: http://localhost:8080
- H2 Console: http://localhost:8080/h2-console (JDBC URL: `jdbc:h2:mem:jobtracker`, user: `sa`, blank password)

## API Reference

### Spring Boot Backend (`http://localhost:8080/api/jobs`)

| Method | Endpoint | Description |
| --- | --- | --- |
| `POST` | `/api/jobs` | Create a new job application |
| `GET` | `/api/jobs` | List all jobs (optional `?status=Applied` filter) |
| `GET` | `/api/jobs/{id}` | Get a single job by ID |
| `PUT` | `/api/jobs/{id}` | Update an existing job (partial updates supported) |
| `DELETE` | `/api/jobs/{id}` | Delete a job application |
| `GET` | `/api/jobs/search?keyword=...` | Case-insensitive search across company name and title |
| `POST` | `/api/jobs/{id}/analyze` | Send a job description to the AI agent and persist the result |
| `PUT` | `/api/jobs/{id}/ai-analysis` | Manually save an AI analysis payload for a job |

All Spring Boot endpoints return a consistent wrapper:

```json
{
  "success": true,
  "message": "Job application created successfully",
  "data": { }
}
```

### Python AI Agent (`http://127.0.0.1:8001`)

| Method | Endpoint | Description |
| --- | --- | --- |
| `GET` | `/` | Basic service status |
| `GET` | `/health` | Health check endpoint |
| `POST` | `/analyze` | Analyze a `job_description` using LangGraph + Groq |

Example request:

```bash
curl -X POST http://127.0.0.1:8001/analyze \
  -H "Content-Type: application/json" \
  -d '{"job_description": "We are hiring a backend engineer with Java 21, Spring Boot, and PostgreSQL experience."}'
```

## Project Structure

```text
AI-Job-Tracker/
├── .github/
│   ├── ISSUE_TEMPLATE/          # Bug report and feature request forms
│   ├── workflows/ci.yml         # Maven & Python CI checks
│   ├── dependabot.yml           # Automated dependency updates
│   └── PULL_REQUEST_TEMPLATE.md
├── ai-agent/
│   ├── agent/
│   │   ├── __init__.py
│   │   ├── graph.py             # LangGraph state machine & Groq client
│   │   └── prompts.py           # System & analysis prompt templates
│   ├── .env.example             # Environment variable template
│   ├── main.py                  # FastAPI server & endpoints
│   ├── proxy.py                 # Debug proxy script (cleanup tracked in issues)
│   └── requirements.txt         # Python dependencies
├── assets/
│   └── screenshot.svg           # Placeholder preview image
├── src/main/
│   ├── java/com/jobtracker/
│   │   ├── client/AiAgentClient.java
│   │   ├── controller/
│   │   ├── model/Job.java
│   │   ├── repository/JobRepository.java
│   │   ├── service/
│   │   └── JobTrackerApplication.java
│   └── resources/
│       ├── application.properties
│       └── static/              # index.html, app.js, styles.css
├── CODE_OF_CONDUCT.md
├── CONTRIBUTING.md
├── LICENSE
├── pom.xml
└── SECURITY.md
```

## Contributing

Contributions of all sizes are welcome! Check out the **[open issues](https://github.com/Gurpreetsingh1293/AI-Job-Tracker/issues)** — look for `good first issue` and `help wanted` labels to get started.

Please read [CONTRIBUTING.md](CONTRIBUTING.md) and our [Code of Conduct](CODE_OF_CONDUCT.md) before opening a pull request.

## Roadmap

Key areas open for community contributions include:

- Aligning LLM provider naming, health check metadata, and optional Gemini fallback
- Hardening frontend rendering (XSS escaping), wiring search/filter UI, and adding Edit Job modal
- Rendering all AI analysis fields (`job_summary`, `nice_to_have_skills`, `experience_level`, `key_responsibilities`, `company_culture_hints`, `match_difficulty_reason`)
- Proper HTTP error handling, Bean Validation, and `JobStatus` enum in Spring Boot
- Automated unit & integration tests (JUnit/MockMvc and `pytest`)
- Docker Compose setup and persistent database support (file-backed H2 / PostgreSQL)

## Security

Please report security vulnerabilities responsibly by following [SECURITY.md](SECURITY.md). Never commit `.env` files or API keys.

## License

This project is licensed under the [MIT License](LICENSE).
