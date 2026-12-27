
# AI Engineering Instructions

## Project Overview

This repository is a reusable, production-oriented DevOps CI
reference lab for learning and experimenting with CI pipelines.

The infrastructure runs locally using Docker Desktop on
an Apple Silicon Mac with 16 GB RAM.

## Architecture

GitHub -> Jenkins -> Maven -> JUnit -> JaCoCo ->
SonarQube Quality Gate -> Nexus -> Docker Image

## Technology Standards

- Java 21
- Spring Boot
- Maven
- JUnit 5 and MockMvc
- JaCoCo
- Jenkins Pipeline as Code
- Docker and Docker Compose
- SonarQube
- Sonatype Nexus Repository

Use versions defined in the existing project configuration.
Do not upgrade dependencies without explaining the reason.

## Engineering Principles

- Follow production-oriented engineering practices.
- Keep the architecture simple and reusable.
- Prefer configuration as code.
- Preserve the existing repository structure.
- Avoid unnecessary tools and infrastructure.
- Prefer pinned, compatible dependency versions.
- Support ARM64 and Apple Silicon.
- Consider local memory and resource limitations.

## CI Pipeline Standards

1. Checkout source code from GitHub.
2. Validate build tools.
3. Compile and execute automated tests.
4. Enforce JaCoCo coverage thresholds.
5. Execute SonarQube analysis.
6. Enforce the SonarQube quality gate.
7. Publish approved JAR and WAR artifacts to Nexus.
8. Archive artifacts and test reports.
9. Build Docker images using approved artifacts.

Follow the build-once principle.
Do not recompile source code when packaging an approved JAR.

## Security Standards

- Never hardcode passwords, tokens or secrets.
- Use Jenkins Credentials for pipeline authentication.
- Use least-privilege service accounts.
- Never commit .env, private backups or secret files.
- Do not expose internal services publicly without approval.
- Preserve authenticated webhook configurations.

## Infrastructure Standards

- Preserve existing Docker Compose service names.
- Preserve persistent named volumes.
- Use Docker service names for container communication.
- Use localhost ports for host-side browser access.
- Do not delete persistent data or reset services without approval.
- Avoid unnecessary container restarts.

## AI Modification Workflow

Before making changes:

1. Read README.md and AGENTS.md.
2. Inspect the existing source code and configuration.
3. Understand the current architecture.
4. Identify dependencies and affected files.
5. Preserve working functionality.

When making changes:

- Modify existing files rather than creating duplicate structures.
- Provide complete replacement files when practical.
- Keep modifications minimal and maintainable.
- Update relevant documentation.
- Do not introduce unrelated changes.
- Do not introduce additional tools without approval.

After making changes:

- Validate syntax and configuration.
- Execute relevant tests where possible.
- Explain what changed and why.
- Provide exact commands for local verification.
- Clearly disclose anything that could not be tested.

## Current Project Scope

This project focuses on Continuous Integration.

Do not introduce Kubernetes, Terraform, Helm, Argo CD,
Trivy, JFrog or deployment automation unless requested.

## Documentation Standards

README.md is the canonical project documentation.

Keep architecture, configuration, setup instructions,
validation steps and troubleshooting information accurate.

Do not mark a capability as verified until it has been tested.
