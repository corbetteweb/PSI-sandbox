# PSI Walking Skeleton POC — Retrospective

## Purpose

This proof of concept started as a simple Java walking skeleton and evolved into a small, end-to-end delivery slice that demonstrates:

**React → Spring Boot → validation/service layer → JPA → SQL → health/observability → automated testing → Docker → CI/CD → Azure**

The goal was intentionally not to build a large application. The goal was to prove the **complete engineering path with the smallest practical feature surface**.

## What was built

The POC includes:

- React 19 + TypeScript frontend
- Java 25 + Spring Boot backend
- Spring MVC + validation
- Spring Data JPA
- H2 for zero-config local development
- Azure SQL Database for the Azure profile
- Flyway-managed schema migrations
- purpose-built application/database status endpoint
- OpenAPI / Swagger
- Actuator, Prometheus, OpenTelemetry foundations, structured logs, and access logs
- frontend and backend automated tests
- integrated Docker packaging
- GitHub Actions CI on every branch
- Azure Container Apps deployment path
- Azure Container Registry
- Azure SQL Database (free offer)
- Bicep infrastructure-as-code
- OIDC and managed-identity-based Azure access patterns

## What worked well

The strongest design decision was keeping the POC **small but complete**.

Instead of building separate frontend and backend deployment systems, the React application is compiled and packaged into the Spring Boot artifact. The resulting Docker image contains the full vertical slice and can be run locally or promoted into Azure.

The same principle was applied to local development. H2 keeps the application easy to run without external infrastructure, while the Azure profile switches to Azure SQL Database and Flyway for persistent cloud storage and controlled schema evolution.

CI also became a first-class part of the POC. Every branch is automatically checked through:

1. deterministic frontend installation using the committed lockfile,
2. frontend unit tests,
3. React production build,
4. Azure Bicep validation,
5. Java/Spring/Flyway verification, and
6. integrated Docker image construction.

This made GitHub Actions—not conversational confidence—the objective source of truth for whether a change was ready.

## What changed during the POC

The project initially focused heavily on the backend. That created useful Java/Spring functionality, but it also exposed an important lesson: a technically functional service is not the same thing as a completed walking skeleton.

Reviewing the implementation against the full acceptance criteria surfaced missing or weaker areas, including:

- a working frontend,
- deterministic frontend dependency management,
- frontend automated testing,
- readable API validation errors,
- persistent cloud database support,
- controlled database migrations,
- Azure deployment sequencing,
- cloud identity and credential handling,
- branch-environment cleanup, and
- clearer application/database health evidence.

Those findings drove a second hardening pass.

## Key engineering improvements

Several early implementation choices were replaced with stronger patterns:

| Early approach | Final approach |
| --- | --- |
| Basic Hello World backend | Complete React → API → JPA → SQL vertical slice |
| Frontend dependency ranges only | Committed lockfile + `npm ci` |
| Minimal frontend verification | Vitest coverage + production build in CI |
| Raw API error handling | Parsed Problem Details with readable validation messages |
| Hibernate-managed deployed schema | Flyway migrations + Hibernate validation |
| Database administrator at runtime | Dedicated least-privilege `psi_app` role |
| Registry credential handling | Managed identity for Container App image pulls |
| Deployment directly from a branch push | Azure deployment only after successful CI |
| Potential branch-name collisions | Deterministic hashed branch environment names |
| Temporary environments left behind | Branch-deletion cleanup workflow |
| Detailed cloud health metadata | Purpose-built status endpoint + restricted Azure Actuator output |

## Azure architecture

The deployment model is intentionally small:

```text
GitHub
   │
   ├── CI
   │    ├── React tests/build
   │    ├── Bicep validation
   │    ├── Java/Flyway tests
   │    └── Docker build
   │
   └── successful CI
          │
          ▼
      Azure deployment
          │
          ├── Azure Container Registry
          ├── Azure Container Apps
          ├── Azure SQL Database
          └── Log Analytics
```

The application uses a managed identity to pull images from the private registry and a dedicated database role for runtime SQL access.

The current sandbox intentionally keeps the network model simple. Azure SQL private networking (private endpoint) would be a separate production-hardening step rather than expanding this POC beyond its purpose.

## Use of AI

AI was used as an engineering accelerator for:

- repository scaffolding,
- Java/Spring implementation,
- React implementation,
- test generation,
- CI troubleshooting,
- infrastructure-as-code,
- architecture review,
- documentation, and
- iterative debugging.

The most effective workflow became:

**Requirement → implementation → automated verification → inspect the actual result → correct assumptions → document the outcome**

A major lesson was that AI can make fast progress inside a technical layer while still missing a broader acceptance criterion. Automated tests, source review, CI output, and the definition of done therefore remained authoritative.

## What I would do differently

I would define the entire demo and acceptance checklist before writing the first implementation.

That would have made it clearer from the start that the POC needed to prove more than a backend endpoint. The frontend, persistence, health evidence, observability, CI/CD, cloud path, documentation, and demo sequence should all have been explicit work items from day one.

I would also introduce the following immediately rather than during hardening:

- frontend lockfile,
- frontend tests,
- Flyway migrations,
- least-privilege cloud identities,
- branch-environment lifecycle management, and
- the final demo script.

## Outcome

The POC now demonstrates more than whether Java code can run.

It demonstrates a repeatable path for taking a small feature from:

**source code → automated tests → packaged artifact → observable runtime → cloud deployment**

The most important takeaway is:

> **A walking skeleton should have a small feature surface but a complete engineering path.**

That is the pattern I would carry forward into future Platform Custom work.
