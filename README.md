# DevOps CI Lab

A reproducible, local CI engineering lab built on Docker Compose, Jenkins and GitHub. The goal is to develop and verify an application on a dedicated build agent, produce traceable artifacts, enforce quality gates, and later promote those artifacts through a deployment pipeline.

**Current milestone:** Java CI baseline with a Spring Boot web calculator, Maven, JUnit, MockMvc, JaCoCo coverage reports and Jenkins artifact archiving. The code/configuration is prepared; confirm the full build and CI run on your Mac before advancing. SonarQube, Artifactory and CD are deliberately not installed yet.

## Architecture

```text
GitHub repository
       |
       v
Jenkins controller (localhost:8080; zero build executors)
       | WebSocket
       +--> Java agent (Java 21, Maven, persistent dependency cache)
       |       checkout -> clean verify -> JUnit + JaCoCo -> archive JAR
       |
       +--> Python agent (future Python CI)

Docker Compose: calculator service (optional, localhost:8081)
```

Jenkins orchestrates CI; agents compile, test and package. The local calculator service is for manual development/smoke testing and is independent of the controller. It builds from source in Docker. In the later image publishing phase, CI will build a runtime image from the already verified JAR rather than rebuilding it.

## Repository structure

```text
devops-ci-lab/
├── README.md                         # Canonical guide and roadmap
├── docker-compose.yml                # All local services and profiles
├── .env.example                      # Safe environment template
├── .env                              # Local only; ignored by Git
├── .gitignore
├── jenkins/
│   ├── controller/                   # Image, plugins, zero-executor bootstrap
│   ├── agents/
│   │   ├── java/Dockerfile            # Java/Maven build environment
│   │   └── python/Dockerfile          # Python build environment
│   └── casc/                         # Reserved for future JCasC
├── pipelines/
│   └── infrastructure-smoke-test/
│       └── Jenkinsfile                # Agent and tool health checks
├── applications/
│   └── java-demo/
│       ├── pom.xml                    # Dependencies, tests, coverage, package
│       ├── Jenkinsfile                # Application CI pipeline
│       ├── Dockerfile                 # Local build and non-root runtime
│       ├── .dockerignore
│       ├── README.md                  # Link to this canonical guide
│       └── src/
│           ├── main/
│           │   ├── java/com/devopslab/ # Entry point, controller, service, engine
│           │   └── resources/          # App properties and static web UI
│           └── test/java/com/devopslab/ # Unit, API and context tests
├── backups/                          # Local backup staging; contents ignored
└── prompt.txt                        # Original historical planning notes
```

The root Compose project label and the original Jenkins service names, volumes, controller and agent Dockerfiles remain unchanged. There is only one active Compose configuration. No duplicate code for the old command-line calculator remains.

## Prerequisites

- Apple Silicon Mac mini, Docker Desktop with Compose v2, Git and a GitHub repository.
- Java and Maven run inside containers; no host JDK or Maven is required.
- For a 16 GB Mac, start with roughly 8 GB Docker memory (adjust based on observation).
- Existing limits: controller 2 GB, Java agent 2 GB, Python agent 1 GB, optional calculator 512 MB. These are limits, not actual consumption. Stop unneeded services during development.
- A network connection is required on first build for container images and Maven dependencies.

## Upgrade an existing lab from the reviewed archive

This section is for the existing Mac repository, not a fresh clone. Do not delete the existing project folder or run `docker compose down -v`. Your hidden `.git`, real `.env` and named Docker volumes must survive.

1. Download the reviewed archive to Downloads. Back up the *entire* project locally (including hidden files), and keep that backup private.
2. If the previous standalone calculator Compose file exists, stop that old calculator project before switching to the consolidated root Compose file.
3. Merge the reviewed files over the existing folder, then remove only the three superseded files. Inspect the Git diff.

```bash
cd "$HOME/devops-ci-lab"
ditto "$PWD" "$HOME/devops-ci-lab-backup-$(date +%Y%m%d-%H%M%S)"

if [ -f applications/java-demo/compose.yaml ]; then
  docker compose -f applications/java-demo/compose.yaml down
fi

cd "$HOME"
unzip -o "$HOME/Downloads/devops-ci-lab-reviewed.zip"
cd "$HOME/devops-ci-lab"

rm -f applications/java-demo/compose.yaml \
  applications/java-demo/src/main/java/com/devopslab/Calculator.java \
  applications/java-demo/src/test/java/com/devopslab/CalculatorTest.java

git status --short
docker compose config --quiet
```

Run the commands in order. If the backup, shutdown or unzip reports an error, stop and investigate before removing superseded files. The archive intentionally omits `.git`, real `.env`, IDE state, generated artifacts and backup contents. The three removed files remain in your local backup. If you had other edits after the uploaded snapshot, compare against that backup rather than blindly overwriting them. Do not share a ZIP containing your real agent secrets.

## Jenkins foundation

For an existing running lab, verify rather than recreate:

```bash
docker compose ps
docker exec jenkins-java-agent java -version
docker exec jenkins-java-agent mvn -version
```

Jenkins UI: http://localhost:8080 (or your configured port).

For a new clone only, copy the environment template if a real .env does not already exist:

```bash
test -f .env || cp .env.example .env
docker compose up -d --build jenkins
```

Finish the Jenkins initial setup. To register each inbound node in **Manage Jenkins > Nodes**, use:

| Setting | Java | Python |
|---|---|---|
| Node name | java-agent | python-agent |
| Remote root | /home/jenkins/agent | /home/jenkins/agent |
| Labels | java maven | python pytest |
| Executors | 1 | 1 |
| Launch method | Inbound connection (WebSocket) | Inbound connection (WebSocket) |

Copy each node's inbound secret into the corresponding variable in your local .env; never paste it into Git, README files or build logs. Start only the needed agent:

```bash
docker compose up -d --build java-agent
# When working on Python:
# docker compose up -d --build python-agent
```

If the agents are already online, no restart or rebuild is required. The controller's existing Groovy script sets its executors to zero; verify that setting in the UI. The current controller plugin list is retained as-is. JCasC and exact plugin/base-image version locking are later hardening tasks.

To validate both agents, create a Jenkins Pipeline from SCM using script path `pipelines/infrastructure-smoke-test/Jenkinsfile`. Start both agents for this smoke test. It verifies tools, non-root execution, supported ARM64 or x86-64 architecture, and Python virtual environment creation. For Java-only work, leave the Python agent stopped and use the calculator CI pipeline instead.

## Java calculator

A Spring Boot 3.5.8 web app with a responsive HTML/CSS/JavaScript keypad. Binary arithmetic goes through `POST /api/calculate` to a Java service and a pure Java BigDecimal engine. Inputs and results are decimal strings; division uses DECIMAL128 precision. Invalid inputs, excessive result sizes and division by zero return HTTP 400.

### Build and test manually

Always execute commands from the repository root unless stated otherwise. This optional manual build is useful for verifying the application before pushing to GitHub. It uses a separate Maven cache so it does not alter the Jenkins agent cache's ownership.

```bash
docker run --rm \
  -v "$PWD/applications/java-demo:/build" \
  -v devops_ci_lab_java_demo_manual_maven:/root/.m2 \
  -w /build \
  maven:3.9.11-eclipse-temurin-21 \
  mvn -B -ntp clean verify
```

Expected: `BUILD SUCCESS`. The first build can be slower while dependencies download.

| Output | Location (relative to applications/java-demo) |
|---|---|
| Executable JAR | target/java-demo-1.0.0-SNAPSHOT.jar |
| JUnit / Surefire XML | target/surefire-reports/*.xml |
| JaCoCo HTML report | target/site/jacoco/index.html |
| JaCoCo XML report for later SonarQube | target/site/jacoco/jacoco.xml |

The JUnit suite includes arithmetic and validation tests, MockMvc tests for API responses, and an application-context/UI/health smoke test. JaCoCo collects coverage during tests and generates the report during `verify`. There is no minimum coverage gate yet: first measure the baseline; enforce an agreed threshold next.

### Run the web UI

```bash
docker compose up -d --build calculator
docker compose ps
docker compose logs -f calculator
```

Wait for the application to start; Ctrl+C exits only the log viewer. Open http://localhost:8081. The calculator service has profile `app`, so it does not run by default with Jenkins. Explicitly targeting it activates that service without starting the agents.

If port 8081 is busy, change CALCULATOR_HTTP_PORT in your local .env or use `CALCULATOR_HTTP_PORT=8082 docker compose up -d calculator`.

```bash
curl -fsS http://localhost:8081/actuator/health
curl -fsS http://localhost:8081/api/calculate \
  -H 'Content-Type: application/json' \
  -d '{"left":"25","right":"4","operation":"multiply"}'
```

Expected health: {"status":"UP"}; expected API result: {"result":"100"}.

Stop only the calculator when done:

```bash
docker compose stop calculator
```

Do not stop or remove the controller merely to test the web application.

### GitHub integration

Review changes (including any separately edited Dockerfile) before committing:

```bash
git status --short
git diff
git add -A -- README.md .gitignore .env.example docker-compose.yml \
  applications/java-demo pipelines/infrastructure-smoke-test \
  jenkins/casc/README.md backups/.gitkeep
git diff --cached --stat
git diff --cached --name-only
git commit -m "Consolidate Java calculator CI lab and coverage reporting"
git push
```

Confirm that all previously staged changes are intentional before `git commit`. Never stage .env, GitHub tokens, agent secrets, target/ or archives. If a secret has ever been tracked, ignoring the file does not remove it from history; rotate the exposed credential and clean the history as appropriate.

### Configure Jenkins CI

1. Confirm `java-agent` is online and has labels `java maven`.
2. Select **New Item > Pipeline** and name the job `java-demo-ci`.
3. Set **Definition: Pipeline script from SCM**, SCM: Git, repository URL: your existing GitHub repository, and choose Jenkins Credentials if private.
4. Set Branch Specifier to the pushed branch (for example `*/main`).
5. Set Script Path to `applications/java-demo/Jenkinsfile`.
6. Save and select **Build Now**.

Pipeline steps:

| Stage | Responsibility |
|---|---|
| Checkout | Clean workspace then retrieve Git source |
| Validate tools | Report Java and Maven on the agent |
| Build and verify | Compile, run tests, package JAR, generate coverage once |
| JUnit post action | Publish Surefire reports even if the build fails, when present |
| Archive artifact and coverage | Verify JUnit XML and coverage HTML/XML exist; archive/fingerprint JAR and archive coverage report |

No Docker socket or privileged controller access is required for this CI pipeline. The pipeline only builds and verifies with Maven; the local app image is a separate development action. GitHub webhooks cannot reach a loopback-only Jenkins endpoint. Use Build Now initially; SCM polling or a securely reachable webhook endpoint is a later step.

### Application file responsibilities

| File | Responsibility |
|---|---|
| pom.xml | Java 21, Spring Boot dependency management, Surefire 3.5.3 and JaCoCo 0.8.13 |
| Jenkinsfile | CI stages, test reports, coverage report and artifact retention |
| Dockerfile | Multi-stage build; runs the executable JAR under a non-root UID |
| .dockerignore | Excludes local build output and secrets from image build context |
| CalculatorApplication.java | Spring Boot application startup |
| CalculatorController.java | HTTP API and error responses |
| CalculatorService.java | Dependency-injected service layer |
| CalculatorEngine.java | Pure Java arithmetic and validations |
| application.properties | Port, Actuator health and error handling |
| static/index.html, style.css, script.js | UI, styling and HTTP client |
| CalculatorServiceTest.java | JUnit arithmetic and invalid inputs |
| CalculatorControllerTest.java | MockMvc API status and response tests |
| CalculatorApplicationTest.java | Spring Boot context, HTML and health test |

## Where configuration and state belong

| Item | Location |
|---|---|
| Service definitions, ports, resource limits | docker-compose.yml |
| Image/tool definitions | jenkins/**/Dockerfile and application Dockerfile |
| Jenkins plugins/bootstrap | jenkins/controller |
| Application dependencies, tests, coverage | pom.xml |
| Application pipeline logic | applications/java-demo/Jenkinsfile |
| Shared, non-sensitive local variables | .env.example |
| Agent secrets and local overrides | Ignored .env; move to managed secrets later |
| GitHub, SonarQube and registry credentials | Jenkins Credentials |
| Jenkins jobs and runtime state | devops_ci_lab_jenkins_home volume |
| Agent workspaces and Maven cache | Existing named Docker volumes |
| Jenkins global configuration as code | jenkins/casc (future) |
| JARs and reports | Jenkins archive initially; Artifactory later |
| Backups | Private, controlled backup location; never commit secrets |

Do not use `docker compose down -v` on the existing lab; it can erase the persistent volumes, including Jenkins state.

## Implementation roadmap

This README describes the destination as well as the working milestones. Mark actual validation in Git as you complete it, rather than rewriting the project description with every small change.

| Phase | Scope | Acceptance criterion | Status |
|---|---|---|---|
| 1 | Jenkins controller, Java/Python agents, Docker networking, persistent volumes | Both nodes online; smoke test passes | Configured; verify locally |
| 2 | Java web calculator, Maven, JUnit, JaCoCo and Jenkins archive | Green CI build with JAR, test results and coverage | Implemented; verify locally |
| 3 | Coverage baseline enforcement and Python CI | Agree Java coverage thresholds; Python tests and package pass | Planned |
| 4 | SonarQube and quality gate | Import JaCoCo XML; reject a failed quality gate | Planned |
| 5 | JFrog Artifactory | Publish and retrieve versioned artifacts using managed credentials | Planned |
| 6 | Docker image CI, scan, registry and delivery | Build once from the tested JAR; tag, scan and publish | Planned |
| 7 | Production hardening | JCasC, pinned image digests/plugins, backups, secrets, branch protection and monitoring | Planned |
| 8 | CD / Kubernetes | Promote an approved image through controlled environments | Future |

Keep services optional and use native images when possible on ARM64. Confirm SonarQube/Artifactory versions, architecture support, licenses and memory requirements before selecting images. Do not start all heavyweight services simultaneously on the 16 GB Mac.

## Review and limitations

- Verified the existing Jenkins controller and agent definitions, network and named volumes are unchanged.
- Parsed root Compose YAML and Maven POM; checked the JavaScript syntax and a mocked backend keypad flow.
- Compiled the framework-independent Java calculator engine using the Java 21 compiler API and exercised 15 arithmetic/invalid-input scenarios successfully.
- No Maven CLI or Docker daemon was available during this review. The full Spring Boot build, JUnit/MockMvc suite, JaCoCo report generation, container runtime and Jenkins job still need validation on the Mac.
- Spring Boot, Maven, Surefire and JaCoCo versions are selected pinned baselines, not claims of the latest secure releases. Versions managed by Spring Boot are pinned through its parent POM. Existing Jenkins agent tool versions and image tags are not yet locked to immutable digests. Review security updates and dependency vulnerabilities before production use.
