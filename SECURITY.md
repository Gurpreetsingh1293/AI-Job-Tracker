# Security Policy

## Supported Versions

AI Job Tracker is currently in active early development. Security fixes are applied to the latest commit on the `main` branch.

| Branch | Supported |
| --- | --- |
| `main` | Yes |

## Reporting a Vulnerability

**Please do not report security vulnerabilities through public GitHub issues.**

Instead, please report them privately using GitHub Security Advisories:

- https://github.com/Gurpreetsingh1293/AI-Job-Tracker/security/advisories/new

Include as much detail as possible:
- A clear description of the vulnerability and potential impact
- Steps to reproduce or a proof-of-concept
- Affected file(s), endpoint(s), or configuration

The maintainer will acknowledge your report and work with you on a fix and coordinated disclosure timeline.

## Known Development-Mode Defaults

Please be aware of the following before deploying this project outside a local machine:

- **API keys**: Always store `GROQ_API_KEY` (and any other secrets) in `.env` or environment variables — never commit them to Git.
- **CORS**: Both Spring Boot (`@CrossOrigin(origins = "*")`) and FastAPI (`allow_origins=["*"]` with `allow_credentials=True`) are currently permissive for local development and should be restricted before production deployment.
- **H2 Console**: Enabled at `/h2-console` for local debugging with default credentials; disable in production.
- **Frontend rendering**: Known XSS hardening work is tracked in the repository issues; do not expose this app to untrusted public traffic without addressing it first.
