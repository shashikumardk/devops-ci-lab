# Project Structure

## Responsibility of Each Directory & File

| Path | Responsibility |
| :--- | :--- |
| `docker-compose.yml` | Infrastructure deployment |
| `.env` | Local environment variables |
| `.env.example` | Template for environment variables |
| `.gitignore` | Exclude sensitive and generated files |
| `jenkins/controller/` | Controller image and plugin definitions |
| `jenkins/agents/java/` | Java agent image |
| `jenkins/agents/python/` | Python agent image |
| `jenkins/casc/` | Jenkins Configuration as Code |
| `backups/` | Local backup staging |