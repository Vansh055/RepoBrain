
# RepoBrain - Project Instructions

## 1. Project Overview

RepoBrain is an AI-powered repository intelligence and automated code review platform.

Its purpose is to understand complete software repositories, investigate GitHub Pull Requests, identify potential bugs and security issues, and provide context-aware code improvement suggestions.

Tagline: Understand. Analyze. Review.

## 2. Technology Stack

### Backend
- Java 21
- Spring Boot
- Maven
- Spring Web
- Spring Data JPA
- Spring AI

### AI
- Groq API
- Spring AI integration
- LLM-powered code analysis
- RAG and repository context retrieval

### Database
- PostgreSQL
- pgvector

### Frontend
- React
- JavaScript
- Modern responsive UI

### Code Analysis
- JavaParser
- GitHub REST API
- GitHub Webhooks

### Development Tools
- Git and GitHub
- IntelliJ IDEA Community
- VS Code
- Docker when required

## 3. Architecture Principles

- Use clean and maintainable code.
- Follow layered architecture.
- Separate controllers, services, repositories, DTOs and entities.
- Keep business logic out of controllers.
- Use dependency injection.
- Follow REST API conventions.
- Handle exceptions properly.
- Validate incoming requests.
- Avoid unnecessary dependencies.
- Design components to be testable.

## 4. Development Strategy

- Implement the project in small, independently working milestones.
- Do not implement everything in one large operation.
- Explain the purpose of major architectural decisions in implementation summaries.
- Do not introduce unnecessary complexity.
- Preserve existing working functionality.
- Do not silently change the agreed technology stack.

## 5. Git Workflow - Mandatory

After every small, meaningful, successfully completed development milestone:

1. Inspect git status.
2. Review the changes.
3. Run relevant tests.
4. Run the build.
5. Fix errors introduced by the changes.
6. Stage only the files belonging to the completed milestone.
7. Create a meaningful commit.
8. Push the commit to the configured GitHub remote.

Use conventional commit messages:

- feat: for new features
- fix: for bug fixes
- chore: for configuration and maintenance
- docs: for documentation
- test: for tests
- refactor: for code restructuring

IMPORTANT:
- Do not wait for the user to request a commit.
- Commit and push automatically after each successfully verified milestone.
- Never commit code with known failing tests or build errors.
- Never use git add . blindly.
- Never overwrite or discard unrelated user changes.
- Never force push.
- Never amend or rewrite existing commits unless explicitly requested.
- If pushing fails, report the failure and preserve the local commit.
- Do not claim a push succeeded unless Git confirms it.

## 6. Security Rules

- Never hardcode API keys, passwords or tokens.
- Never commit .env files or application secrets.
- Use environment variables for credentials.
- Keep application configuration separate from secrets.
- Do not expose GitHub access tokens.
- Do not send private repository content to external AI providers without authorization.

## 7. Hardware Constraints

Development machine has 8GB RAM.

- Avoid unnecessarily running multiple heavy services.
- Prefer Groq cloud inference over local LLM hosting.
- Keep database and development processes lightweight.
- Avoid unnecessary Docker containers.

## 8. Testing Requirements

- Write tests for important business logic.
- Test REST endpoints.
- Validate database operations.
- Test AI integrations with appropriate mocks where possible.
- Run Maven tests and build before committing.
- Never claim a feature works without verification.

## 9. Project Structure

Maintain a clean monorepo structure:

RepoBrain/
├── AGENTS.md
├── README.md
├── .gitignore
├── backend/
├── frontend/
└── docs/

Create directories when their implementation begins.
Do not generate unnecessary placeholder files.

## 10. Documentation

- Maintain a useful README.
- Document setup instructions.
- Document environment variables without revealing their values.
- Document APIs and architecture.
- Keep documentation updated as features evolve.

## 11. Implementation Behaviour

- Inspect the existing code before making changes.
- Do not duplicate existing functionality.
- Prefer simple, reliable implementations.
- Explain important implementation decisions in the final summary.
- Report files created or modified.
- Report tests and build results.
- Report Git commit hash and push status.

## 12. Main Goal

Build RepoBrain as a functional, reliable, portfolio-quality AI developer tool.

Prioritize correctness, security, maintainability and real-world usefulness over unnecessary features.
