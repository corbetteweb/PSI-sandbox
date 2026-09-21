# PSI Sandbox

A deliberately small Java walking skeleton: enough code to prove that the application can build, test, start, answer an HTTP request, expose a health check, and run through CI/container packaging.

## Baseline

- Java 25 LTS
- Spring Boot 4.1.1
- Maven
- Spring MVC
- Spring Boot Actuator
- JUnit 5 / Spring Boot Test
- GitHub Actions
- Docker

The Java package namespace is `io.github.corbetteweb.psisandbox`, keeping this personal learning sandbox separate from PSI or Atinuda production namespaces.

## What the skeleton proves

1. The application boots.
2. `GET /api/hello` exercises a real HTTP vertical slice through a controller and service.
3. `GET /actuator/health` exposes operational health.
4. Integration tests prove the application over a real random HTTP port.
5. CI runs `mvn verify` for pushes and pull requests.
6. The app can be packaged as an executable JAR or Docker image.

## Run locally

Prerequisites: JDK 25. Maven itself is pinned and fetched automatically by the wrapper below.

```bash
./mvnw verify
./mvnw spring-boot:run
```

Then:

```bash
curl http://localhost:8080/api/hello
curl http://localhost:8080/actuator/health
```

Expected hello response:

```json
{
  "service": "psi-sandbox",
  "status": "ok",
  "version": "0.1.0-SNAPSHOT"
}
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

## Walking-skeleton rule

Keep this repository intentionally small. New infrastructure or domain layers should be added only when a concrete vertical slice requires them. The next sensible extension is persistence behind a real use case, not speculative architecture.
