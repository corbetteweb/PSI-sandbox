# PSI Sandbox

A deliberately small Java walking skeleton that proves build, test, HTTP, validation, API documentation, persistence, observability, CI, and container packaging end to end.

## Baseline

- Java 25 LTS
- Spring Boot 4.1.1
- Maven 3.9.9 via the Maven wrapper
- Spring MVC + Bean Validation
- Spring Data JPA
- H2 in-memory database
- OpenAPI 3 / Swagger UI through springdoc
- Spring Boot Actuator + Micrometer
- Prometheus metrics
- OpenTelemetry tracing foundation
- Structured JSON logging
- JUnit 5 / Spring Boot Test
- GitHub Actions
- Docker

The Java package namespace is `io.github.corbetteweb.psisandbox`, keeping this personal learning sandbox separate from PSI or Atinuda production namespaces.

## What the skeleton proves

1. The application boots.
2. `GET /api/hello` outputs **Hello world** while also returning service/status/version metadata.
3. `POST /api/widgets` and `GET /api/widgets` exercise HTTP → validation → service → JPA repository → H2 persistence.
4. Invalid widget requests return HTTP 400 Problem Details with field-level errors.
5. `GET /v3/api-docs` publishes the generated OpenAPI contract and Swagger UI is available under `/swagger-ui/`.
6. `GET /actuator/health` exposes operational health.
7. `GET /actuator/metrics` and `GET /actuator/prometheus` expose Micrometer metrics, including the custom `psi.widget.created` counter.
8. Widget creation is wrapped in a Micrometer Observation, providing a tracing instrumentation point.
9. Console logs use Spring Boot's Logstash-compatible structured JSON format.
10. Unit and integration tests run through the pinned Maven wrapper.
11. CI verifies the application and builds the Docker image on every branch.

## Run locally

Prerequisite: JDK 25. Maven 3.9.9 is pinned and fetched automatically by the wrapper.

```bash
./mvnw verify
./mvnw spring-boot:run
```

Then:

```bash
curl http://localhost:8080/api/hello
curl -X POST http://localhost:8080/api/widgets \
  -H 'Content-Type: application/json' \
  -d '{"name":"Walking Skeleton Widget"}'
curl http://localhost:8080/api/widgets
curl http://localhost:8080/v3/api-docs
curl http://localhost:8080/actuator/health
curl http://localhost:8080/actuator/metrics/psi.widget.created
curl http://localhost:8080/actuator/prometheus
```

The hello endpoint returns a payload like:

```json
{
  "message": "Hello world",
  "service": "psi-sandbox",
  "status": "ok",
  "version": "0.1.0-SNAPSHOT"
}
```

Open Swagger UI at `http://localhost:8080/swagger-ui/index.html`.

## Observability note

The sandbox enables an OpenTelemetry tracer and instruments Widget creation through Micrometer Observation, but OTLP trace/log export is intentionally disabled until there is a real collector endpoint. Prometheus metrics remain locally scrapeable, and structured JSON logs are emitted to the console.

## Persistence note

H2 is intentionally in-memory and the schema is created/dropped with the application. It proves the persistence path without pretending to be a production database strategy.

## Package and run

```bash
./mvnw clean package
java -jar target/psi-sandbox-0.1.0-SNAPSHOT.jar
```

## Docker

```bash
docker build -t psi-sandbox .
docker run --rm -p 8080:8080 psi-sandbox
```

## Walking-skeleton rule

Keep this repository intentionally small. Add infrastructure only when a concrete vertical slice needs it.
