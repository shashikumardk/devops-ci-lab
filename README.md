# DevOps CI Lab

Local, Docker-hosted Java CI lab on Apple Silicon: GitHub → Jenkins → Maven/JUnit/JaCoCo → SonarQube Quality Gate → Nexus Maven repository → local Docker image from the approved JAR.

**Scope:** core CI only. No Trivy, registry, CD, Kubernetes or Configuration as Code work is required. The existing Python agent and configuration placeholders are retained but are not part of the Java flow.

## Current baseline and final acceptance

The prior Jenkins build passed all 16 tests, the 80% JaCoCo line/branch checks, SonarQube analysis and its authenticated Quality Gate; it archived the JAR. SonarQube reported 96.2% coverage, zero open/confirmed issues and zero duplication for its analyzed scope. This update adds a test for the servlet initializer, an attached WAR, Nexus publishing and a runtime-only Docker image recipe. Validate this new version locally; old build results do not prove the new packaging works.

| Stage | Action |
|---|---|
| Checkout | Clean Java agent workspace and fetch GitHub main |
| Build and verify | Java 21 / Maven, JUnit, JaCoCo 80% line and branch gates; create JAR and WAR |
| SonarQube Analysis | Use existing SonarQube server/token and JaCoCo XML |
| SonarQube Quality Gate | Receive and authenticate webhook, stop on non-OK result |
| Publish JAR and WAR to Nexus | Upload existing JAR, attached WAR and POM in one Maven invocation; no rebuild |
| Archive artifact and coverage | Archive/fingerprint JAR/WAR; retain JaCoCo reports |
| Build image | On Mac, use the approved JAR downloaded from Nexus or the successful Jenkins archive; no compilation |

## Quick upgrade (existing Mac repository)

Do not delete your existing repository or run `docker compose down -v`. The ZIP contains project files under devops-ci-lab/ and intentionally omits .git, .env, generated binaries, IDE state and private backup contents. Merge it over the existing repository; do not replace your local .env with the example. If you made new local changes since uploading the ZIP, compare them with the backup first.

On your Mac, from the existing repository:

```bash
cd ~/devops-ci-lab
git status --short
git ls-files -- .env
git check-ignore .env
```

The first Git check for tracked .env should produce nothing; the ignore check should print .env. If not, stop before committing and address exposure. The supplied input ZIP included a real .env and Git metadata and a secret-looking standalone line in plugins.txt. They are not included in this deliverable (plugins.txt is cleaned). Treat potentially exposed secrets as compromised: rotate any affected token/password/inbound secret and, if the line is the SonarQube webhook secret, replace it in SonarQube and the Jenkins webhook credential together. Verify the existing gate again after any rotation. If already committed, remove secrets from tracked files/history as appropriate; ignoring a file does not remove history. Do not share raw secrets.

```bash
cd ~/devops-ci-lab
git diff --stat
ditto "$PWD" "$HOME/devops-ci-lab-backup-$(date +%Y%m%d-%H%M%S)"
cd ~
unzip -o "$HOME/Downloads/devops-ci-lab-final-ci.zip"
cd ~/devops-ci-lab
docker compose --profile quality --profile artifacts config --quiet
git status --short
```

Keep the private backup secure; it contains local settings. Existing Jenkins, agents, calculator, SonarQube and PostgreSQL definitions and named volumes are preserved. Do not rebuild/restart them simply to add Nexus.

## Fast setup: Nexus

### 1. Start only the new repository

```bash
cd ~/devops-ci-lab
docker compose up -d nexus
docker compose ps nexus
docker compose logs --tail=50 nexus
```

Wait for Nexus to start (the first boot can take several minutes). Then:

```bash
curl -fsS http://localhost:8082/service/rest/v1/status
docker exec jenkins-java-agent curl -fsS http://nexus:8081/service/rest/v1/status
docker stats --no-stream
```

The status endpoint may return an empty body on success (HTTP 200). A nonzero exit or connection refusal means wait/check the logs. Docker Hub lists the pinned sonatype/nexus3:3.99.2-ubi tag for ARM64. The host UI is http://localhost:8082 and the internal container URL is http://nexus:8081. The 3 GiB container limit, 1 GiB Java heap and 1 GiB direct memory are lab tuning, not production sizing. If Docker is tight on memory, stop optional services first:

```bash
docker compose stop python-agent calculator
```

Do not stop SonarQube, PostgreSQL, Jenkins or the Java agent while running CI. On restarts ensure the Linux VM vm.max_map_count still meets your SonarQube requirement.

### 2. Initialize Nexus and create the publishing account (one UI session)

1. Visit http://localhost:8082. Sign in as admin. Retrieve the initial password privately on your Mac with `docker compose exec -T nexus cat /nexus-data/admin.password` (do not share it). Change it during the setup wizard; disable anonymous access.
2. In Administration / Repository / Repositories, verify the hosted Maven2 repositories **maven-snapshots** (Snapshot, Allow redeploy) and **maven-releases** (Release, Disable redeploy). If absent, create Maven2 (hosted) repositories with those exact names and policies. Use the default blob store. The current version is 1.0.0-SNAPSHOT, so the first build publishes only to maven-snapshots.
3. In Administration / Security / Roles, create a Nexus role with ID and name `ci-maven-publisher`. Add these repository privileges (four for each repository; no delete and no admin):
   - nx-repository-view-maven2-maven-snapshots-browse
   - nx-repository-view-maven2-maven-snapshots-read
   - nx-repository-view-maven2-maven-snapshots-add
   - nx-repository-view-maven2-maven-snapshots-edit
   - nx-repository-view-maven2-maven-releases-browse
   - nx-repository-view-maven2-maven-releases-read
   - nx-repository-view-maven2-maven-releases-add
   - nx-repository-view-maven2-maven-releases-edit
4. In Administration / Security / Users, create an active local user `ci-publisher` with a strong password and assign only `ci-maven-publisher`. Retain the password securely; do not use the admin account for Jenkins. If a mandatory email field appears, enter your own appropriate email.
5. In [Jenkins Global Credentials](http://localhost:8080/manage/credentials/store/system/domain/_/), Add Credentials → Username with password. Scope **Global**, username `ci-publisher`, password from step 4, ID **nexus-publisher**, description `Nexus Maven artifact publishing`. Save.

No new Jenkins plugin is required if the usual Credentials Binding plugin is installed (the withCredentials step must be available). The checkout and Sonar credentials remain unchanged. No real password is placed in Git, the POM or command arguments. ci/maven-settings.xml uses Maven's environment substitution; Jenkins injects the credential just for the upload.

### 3. Commit only intended files and run

Set up Nexus and its Jenkins credential **before** pushing, because SCM polling automatically triggers the pipeline. If previously staged files exist, review them before committing.

```bash
cd ~/devops-ci-lab
git diff --stat
git diff --cached --name-only
git ls-files -- .env
git check-ignore .env
git add -- README.md .gitignore .env.example docker-compose.yml \
  jenkins/controller/plugins.txt applications/java-demo
git diff --cached --stat
git diff --cached --name-only
git commit -m "feat(ci): publish verified JAR and WAR to Nexus"
git push origin main
```

No actual .env, credentials, generated target/ or Git metadata should be included. If unrelated staged files or secrets appear, stop and unstage them appropriately before committing. Do not use git add -A.

Open [java-demo-it](http://localhost:8080/job/java-demo-it/). Wait for SCM polling (every five minutes) or use Build Now once. Expected: 17 tests, JaCoCo gates met, SonarQube Quality Gate OK, Nexus upload BUILD SUCCESS, artifact archive and job SUCCESS.

Open Nexus → Browse → maven-snapshots → com → devopslab → java-demo → 1.0.0-SNAPSHOT. Confirm POM, JAR and classifier web WAR with the same timestamp/build number. Nexus uses timestamped snapshot filenames; Jenkins archives the original names. A repeated snapshot build is allowed. Release versions are immutable; bump the version before republishing a release. If the upload fails, inspect the exact error (401 = authentication, 403 = permission, 400 = policy or redeployment, connection error = network/status). Maven deploy is not transactionally atomic; failed uploads may leave partial artifacts. Only take a complete successful build for the next step.

## Java calculator

### Packaging and optional manual test

The main Maven artifact is com.devopslab:java-demo:1.0.0-SNAPSHOT (JAR). The web-war profile attaches a WAR with classifier web at the same coordinates. It includes compiled application classes and static UI, but excludes embedded Tomcat libraries; the application extends SpringBootServletInitializer for traditional deployment on an external compatible Tomcat 10.1 / Jakarta Servlet 6 container. This WAR is not intended for java -jar. The executable JAR retains Spring Boot's embedded server and is the image input.

Optional local verification before pushing:

```bash
docker run --rm \
  -v "$PWD/applications/java-demo:/build" \
  -v devops_ci_lab_java_demo_manual_maven:/root/.m2 \
  -w /build maven:3.9.11-eclipse-temurin-21 \
  mvn -B -ntp -Pweb-war clean verify
ls -lh applications/java-demo/target/*.jar applications/java-demo/target/*.war
```

Expected files:
- target/java-demo-1.0.0-SNAPSHOT.jar — executable Spring Boot JAR.
- target/java-demo-1.0.0-SNAPSHOT-web.war — external servlet container WAR.
- target/surefire-reports/*.xml and target/site/jacoco/{index.html,jacoco.xml}.

This optional manual build does not publish. CI creates both binaries once, then deploy-file uploads the already-built files without rebuilding after the gate. The existing sonar stage checks the code and JaCoCo report from that same workspace. The original JAR-only build and Dockerfile remain usable without the web-war profile.

### Final Docker image: build from an approved artifact

After a successful Jenkins run, download its JAR from Nexus (Browse → maven-snapshots → com/devopslab/java-demo/1.0.0-SNAPSHOT → correct timestamped JAR → download) or use the exact archived JAR from that successful Jenkins build. Ensure it is the JAR, not the WAR, POM or a checksum. Use a tag matching the successful Jenkins build number; below is an example using build 13, replace it with the new build number.

```bash
cd ~/devops-ci-lab
bash applications/java-demo/ci/build-image.sh \
  "$HOME/Downloads/java-demo-1.0.0-SNAPSHOT.jar" \
  devops-ci-calculator:1.0.0-build13
docker image ls devops-ci-calculator
docker run -d --rm --name ci-calculator-verified \
  --memory=512m -p 127.0.0.1:8083:8080 \
  devops-ci-calculator:1.0.0-build13
```

If Nexus downloaded a timestamped filename instead, pass that actual path. The script makes a temporary Docker context containing only app.jar and invokes the runtime-only Dockerfile.artifact. It runs the application as non-root and does not run Maven or include source or secrets. Port 8083 keeps the existing calculator on 8081 and Nexus on 8082 undisturbed.

Wait until the app is ready, then:

```bash
curl -fsS http://localhost:8083/actuator/health
curl -fsS http://localhost:8083/api/calculate \
  -H 'Content-Type: application/json' \
  -d '{"left":"25","right":"4","operation":"multiply"}'
docker stop ci-calculator-verified
```

Expected health UP and result 100. The image remains locally; no registry or CD required. This is intentionally a manual image-build step after the CI job rather than giving the Jenkins container Docker socket access. The original docker compose up -d --build calculator remains a separate source-build development workflow.

## Existing services and credentials

| Service | Mac access | Internal URL |
|---|---|---|
| Jenkins | localhost:8080 | jenkins:8080 |
| Java agent | internal | java-agent |
| Python agent | internal | python-agent |
| SonarQube | localhost:9000 | sonarqube:9000 |
| PostgreSQL | internal | sonar-db:5432 |
| Calculator | localhost:8081 | optional app profile |
| Nexus | localhost:8082 | nexus:8081 |

Existing Jenkins job: Pipeline from SCM, Git URL https://github.com/shashikumardk/devops-ci-lab.git, credentials github-devops-ci-lab, branch */main, script path applications/java-demo/Jenkinsfile. The existing agent label is java && maven. SonarQube server name SonarQube-Local, server URL http://sonarqube:9000, analysis credential sonarqube-token (Secret text, Global), webhook http://jenkins:8080/sonarqube-webhook/ and matching secret credential sonarqube-webhook-secret (Secret text, Global). Keep webhook validation enabled with only the Jenkins container IP allowed; update it if the container recreation changes its address. Nexus credential is Username with password, Global, nexus-publisher.

For a fresh lab, copy .env.example only if .env does not exist, configure Jenkins inbound nodes with the correct names, labels and secrets, start Jenkins and agents, initialize SonarQube with its DB password and project key devops-ci-lab-java-demo, then configure the Jenkins credentials above. Existing installations should not repeat this.

## Repository layout and ownership

| File | Purpose |
|---|---|
| docker-compose.yml | All services, profiles, persistent volumes, ports, memory limits |
| .env.example | Safe template; actual .env stays private and ignored |
| jenkins/controller/plugins.txt | Jenkins plugins; only plugin IDs/version entries |
| jenkins/agents/*/Dockerfile | Existing agent build tools |
| pipelines/infrastructure-smoke-test/Jenkinsfile | Existing optional agent validation |
| applications/java-demo/pom.xml | Spring Boot 3.5.8, Java 21, JaCoCo rules, optional WAR attachment |
| applications/java-demo/Jenkinsfile | Test, quality gate, Nexus upload, archive |
| applications/java-demo/ci/maven-settings.xml | Secret-free settings referencing Jenkins-injected environment |
| applications/java-demo/ci/publish-artifacts.sh | Upload POM, JAR and classifier WAR without rebuilding |
| applications/java-demo/Dockerfile | Existing source-build development image |
| applications/java-demo/Dockerfile.artifact | Runtime-only approved artifact image |
| applications/java-demo/ci/build-image.sh | Mac-side Docker build of downloaded approved JAR |
| applications/java-demo/src | Application UI, REST/controller/service and tests |
| backups/ | Local backup staging; never commit contents |

Nexus data persists in devops_ci_lab_nexus_data. Jenkins home, agent workspaces and Maven cache, SonarQube and DB volumes are preserved. Never remove named volumes just to restart services.

## Scope and validation limits

- The original Jenkins job/quality analysis was proven successful in the provided logs. New WAR packaging, Nexus upload, and image runtime must be validated on the Mac.
- Static checks and a mocked Maven upload/image command check were performed on this update. Maven CLI and a Docker daemon were not available in the review workspace; no actual new build, external Tomcat deployment or Nexus connectivity was executed there.
- The first WAR deployment to an actual compatible external Tomcat would need its own runtime test; Docker uses the JAR instead. Dependency vulnerability scanning and frontend/Dockerfile analysis are not implied by a passing SonarQube gate.
- Locally bound HTTP and the constrained Nexus memory are for this single-machine learning environment. For production, use HTTPS, appropriate sizing and supported security updates.
- This is the final scoped CI exercise. Once both Nexus artifacts and the JAR-based Docker image are validated, the lab's current objective is complete.

## References

- https://help.sonatype.com/en/cloud-deployments.html
- https://hub.docker.com/r/sonatype/nexus3/tags
- https://help.sonatype.com/en/browsing-repositories.html
- https://docs.spring.io/spring-boot/how-to/deployment/traditional-deployment.html
- https://maven.apache.org/plugins/maven-war-plugin/war-mojo.html
- https://maven.apache.org/plugins/maven-deploy-plugin/deploy-file-mojo.html
