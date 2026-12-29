# Contributing to AI Job Tracker

Thank you for your interest in contributing to **AI Job Tracker**! Whether you are fixing a typo, squashing a bug, adding tests, or building a new feature, your help is welcome.

## Ways to Contribute

- **Fix bugs or tackle features** from the [Issues](https://github.com/Gurpreetsingh1293/AI-Job-Tracker/issues) tab — start with `good first issue` or `help wanted`.
- **Improve documentation** (README, API docs, inline comments, screenshots).
- **Add tests** for the Spring Boot backend (`src/test/`) or Python AI agent (`ai-agent/tests/`).
- **Report bugs** or **propose features** using our issue templates.

## Getting Started

1. **Fork** the repository on GitHub and **clone** your fork:
   ```bash
   git clone https://github.com/<your-username>/AI-Job-Tracker.git
   cd AI-Job-Tracker
   ```
2. **Add the upstream remote**:
   ```bash
   git remote add upstream https://github.com/Gurpreetsingh1293/AI-Job-Tracker.git
   ```
3. **Create a feature branch** from `main`:
   ```bash
   git checkout -b fix/short-description
   # or
   git checkout -b feat/short-description
   ```
4. **Set up your local environment**:
   - Follow the [Quick Start](README.md#quick-start) instructions for both the Python AI agent and the Spring Boot backend.
   - Copy `ai-agent/.env.example` to `ai-agent/.env` and never commit your `.env` file or API keys.

## Coding Guidelines

### Java (Spring Boot)
- Target **Java 21** and follow standard Java naming conventions.
- Keep controllers thin; place business logic in `service/` and external HTTP logic in `client/`.
- Use constructor injection and keep response envelopes consistent with `ApiResponse<T>`.
- Add JUnit 5 / MockMvc tests for new behavior whenever possible.

### Python (FastAPI / LangGraph)
- Follow **PEP 8** formatting and include type hints on public functions and Pydantic models.
- Never log or expose secret keys or raw stack traces in API responses.
- Keep prompt templates in `ai-agent/agent/prompts.py` and workflow logic in `ai-agent/agent/graph.py`.

### Frontend (HTML / CSS / JS)
- Always escape untrusted/dynamic text before inserting into the DOM (prefer `textContent` over `innerHTML`).
- Keep UI changes responsive across desktop and mobile viewports.
- Include screenshots or short screen recordings in PRs that change the UI.

## Verification Before Submitting a PR

Run the checks relevant to your changes:

```bash
# Backend (from repo root)
mvn test

# Python AI agent syntax check
python -m compileall -q ai-agent

# If pytest tests exist
cd ai-agent && pytest
```

## Commit Messages

Please use clear, concise commit messages — [Conventional Commits](https://www.conventionalcommits.org/) are encouraged:

- `feat: add status filter dropdown to dashboard`
- `fix: escape job fields before rendering table rows`
- `docs: update Groq environment variables in README`
- `test: add MockMvc tests for JobController`
- `chore: remove duplicate langchain-groq entry`

## Pull Request Process

1. Keep each PR focused on a single issue or logical change.
2. Reference the issue it closes (e.g., `Fixes #12`).
3. Fill out the [Pull Request template](.github/PULL_REQUEST_TEMPLATE.md).
4. Ensure CI checks pass and respond to review feedback constructively.

## Code of Conduct

All contributors are expected to follow our [Code of Conduct](CODE_OF_CONDUCT.md).
