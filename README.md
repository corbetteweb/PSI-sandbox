# PSI Sandbox

A deliberately small full-stack walking skeleton proving browser UI → HTTP API → validation → service → JPA → SQL database → health/observability → CI/CD → Azure.

## Baseline

- React 19 + TypeScript + Vite
- Java 25 LTS
- Spring Boot 4.1.1
- Maven 3.9.9 via the Maven wrapper
- Spring MVC + Bean Validation
- Spring Data JPA
- H2 for zero-config local/test execution
- Azure SQL Database for the Azure profile
- Flyway schema migrations for Azure
- OpenAPI 3 / Swagger UI
- Spring Boot Actuator + Micrometer + Prometheus
- OpenTelemetry tracing foundation
- Structured JSON application logs + Tomcat access logs
- JUnit integration tests
- GitHub Actions CI on every branch
- Azure Container Apps + Azure Container Registry
- Azure SQL Database (free offer)
- Bicep infrastructure definition
- Docker

The Java package namespace is `io.github.corbetteweb.psisandbox`, keeping this personal learning sandbox separate from PSI production namespaces.

## What the skeleton proves

1. The React UI loads application, API, and database health through a purpose-built `/api/status` check.
2. `GET /api/hello` outputs **Hello world** with service/status/version metadata.
3. The UI can create and list widgets through `POST/GET /api/widgets`.
4. Widget requests exercise React → Spring MVC → validation → service → JPA → SQL.
5. Invalid requests return HTTP 400 Problem Details with field-level errors.
6. `GET /api/status` verifies DB connectivity without exposing database metadata; local `/actuator/health` still provides detailed acceptance evidence.
7. OpenAPI, Prometheus metrics, tracing instrumentation, structured logs, and access logs are available.
8. CI installs the exact frontend lockfile, runs frontend unit tests, builds React, validates Bicep, verifies Java/Flyway tests, and builds the integrated Docker image on every branch.
9. The Azure workflow can deploy each Git branch as its own Container App after the documented OIDC credentials and shared Bicep infrastructure are configured.
10. A post-deployment PSPC-4 workflow validates the live `main` environment by checking UI/API/database health, creating a real widget, restarting the active Container App revision, and confirming Azure SQL persistence afterward.

## Check out

```bash
git clone https://github.com/corbetteweb/PSI-sandbox.git
cd PSI-sandbox
```

## Run locally

Prerequisites: JDK 25 and Node.js 22. Maven 3.9.9 is fetched automatically by the wrapper. On Windows, run the commands below from Git Bash, or use `mvnw.cmd` in place of `./mvnw`.

Terminal 1:

```bash
./mvnw verify
./mvnw spring-boot:run
```

Terminal 2:

```bash
cd frontend
npm ci
npm run dev
```

Open `http://localhost:5173`. Vite proxies `/api` and `/actuator` to Spring Boot on port 8080.

Useful backend URLs:

```text
http://localhost:8080/api/hello
http://localhost:8080/api/widgets
http://localhost:8080/api/status
http://localhost:8080/actuator/health
http://localhost:8080/actuator/prometheus
http://localhost:8080/swagger-ui/index.html
```

## Health and persistence

The default profile uses H2 in-memory storage so local tests require no infrastructure.

The Azure profile uses Azure SQL Database and Flyway. Flyway owns schema creation/evolution and Hibernate uses `ddl-auto: validate` rather than mutating the deployed schema.

```bash
SPRING_PROFILES_ACTIVE=azure
SPRING_DATASOURCE_URL=jdbc:sqlserver://<server>.database.windows.net:1433;database=psisandbox;encrypt=true
SPRING_DATASOURCE_USERNAME=<user>
SPRING_DATASOURCE_PASSWORD=<password>
```

The deployed UI calls `/api/status`, which reports application and database UP/DOWN state without returning connection metadata. In Azure, Actuator exposure is limited to `/actuator/health` with details hidden. Detailed Actuator DB evidence remains available under the local profile for acceptance testing.

## Logs

Locally, runtime logs are written to:

- `logs/application.log` — structured application/error log
- `logs/access*.log` — Tomcat HTTP access log

In Azure, container files are ephemeral, so the `azure` profile writes the access log to the console alongside the structured application/error log, and Container Apps forwards both to Log Analytics. To see them:

```bash
# Live tail of one branch app (main is psi-main)
az containerapp logs show -g psi-sandbox-rg -n psi-main --tail 50 --format text
```

or, in the Azure portal, open the `psisandbox-logs` workspace → **Logs** and run:

```kusto
ContainerAppConsoleLogs_CL
| where ContainerAppName_s == "psi-main"
| project TimeGenerated, Log_s
| order by TimeGenerated desc
```

Access entries use Tomcat's common log format (`... "GET /api/status HTTP/1.1" 200 ...`); application entries are JSON with a `level` field, so errors can be filtered with `Log_s has '"level":"ERROR"'`. Log Analytics ingestion lags a few minutes behind the live tail.

## Docker

The Docker build compiles the React UI first and copies it into Spring Boot static resources. The resulting container serves the UI and API from the same origin.

```bash
docker build -t psi-sandbox .
docker run --rm -p 8080:8080 psi-sandbox
```

Open `http://localhost:8080`.

## Azure

Shared infrastructure is defined in `infra/main.bicep`; see `infra/README.md` for the one-time setup.

After the Azure resources and GitHub OIDC secrets exist, every branch push triggers `.github/workflows/deploy-azure.yml`. The workflow:

1. builds the integrated Docker image,
2. pushes it to Azure Container Registry,
3. derives a safe Container App name from the Git branch,
4. creates or updates that branch's Container App,
5. activates the Spring `azure` profile,
6. connects the app to the shared Azure SQL sandbox database, and
7. publishes the branch URL in the GitHub Actions summary.

Azure deployment is triggered only after a successful CI push run for the exact verified commit. Until Azure credentials are configured, the deployment workflow exits successfully with an explicit "deployment skipped" message instead of claiming a remote deployment.

### Live PSPC-4 acceptance

After a successful `main` Azure deployment, `.github/workflows/validate-live.yml` verifies the running system rather than stopping at deployment success. It:

1. resolves the public `psi-main` Container App URL,
2. verifies the React UI, `/api/hello`, `/api/status`, and `/actuator/health`,
3. creates and reads a live widget through the deployed API/JPA/Azure SQL path,
4. restarts the active Container App revision,
5. verifies that the application/database recover and the widget still exists, and
6. captures recent Container App console/access-log evidence.

The final validation also uncovered a branch-environment naming edge case: truncation could leave a trailing hyphen and create an invalid Azure name containing `--`. Deployment and cleanup now normalize the prefix after truncation. A separate Azure `429 Too Many Requests` failure succeeded on retry and was treated as transient provider throttling rather than an application defect.

## AI retrospective

The required one-page AI-assisted engineering retrospective is in `docs/AI_RETROSPECTIVE.md`.

## Walking-skeleton rule

Keep this repository intentionally small. Add infrastructure only when it proves a concrete vertical acceptance criterion.
