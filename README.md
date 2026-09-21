# PSI Sandbox

A deliberately small Java walking skeleton: enough code to prove that the application can build, test, start, answer HTTP requests, persist data, expose health, and run through CI/container packaging.

## Baseline

- Java 25 LTS
- Spring Boot 4.1.1
- Maven 3.9.9 via the Maven wrapper
- Spring MVC
- Spring Data JPA
- H2 in-memory database
- Spring Boot Actuator
- JUnit 5 / Spring Boot Test
- GitHub Actions
- Docker

The Java package namespace is `io.github.corbetteweb.psisandbox`, keeping this personal learning sandbox separate from PSI or Atinuda production namespaces.

## What the skeleton proves

1. The application boots.
2. `GET /api/hello` exercises a basic HTTP vertical slice.
3. `POST /api/widgets` and `GET /api/widgets` exercise HTTP → service → JPA repository → H2 persistence.
4. `GET /actuator/health` exposes operational health.
5. Unit and integration tests run through the pinned Maven wrapper.
6. CI verifies the application and builds the Docker image.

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
curl http://localhost:8080/actuator/health
```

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

## Persistence note

H2 is intentionally in-memory and the schema is created/dropped with the application. It proves the persistence path without pretending to be a production database strategy.

## Walking-skeleton rule

Keep this repository intentionally small. Add infrastructure only when a concrete vertical slice needs it.
