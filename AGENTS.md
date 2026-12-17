# Project Development Rules

## Local-First Development
- Keep both the PostgreSQL database and the application runnable locally during development.
- Do not perform cloud deployments until explicitly requested; verify everything locally first.

## Git Workflow
- Use Git to track changes, but **never run `git commit` or `git push`** unless explicitly instructed by the user.

## Mandatory Build & Test Verification
- After every code generation or modification, compile the project and run the test suite (e.g., `mvn test` / `mvn verify`) to verify everything compiles cleanly and passes before finishing the step.
