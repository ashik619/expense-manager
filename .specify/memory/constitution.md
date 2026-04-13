<!--
Sync Impact Report
- Version change: N/A (template) -> 1.0.0
- Modified principles:
  - Template Principle 1 -> I. Layered Architecture & Clear Boundaries
  - Template Principle 2 -> II. Deterministic Parsing & Data Integrity
  - Template Principle 3 -> III. Unit Tests for Service Layer (NON-NEGOTIABLE)
  - Template Principle 4 -> IV. Integration Tests for REST APIs (NON-NEGOTIABLE)
  - Template Principle 5 -> V. Keep It Simple & Observable
- Added sections:
  - Technology & Architecture
  - Development Workflow & Quality Gates
- Removed sections: None
- Templates requiring updates:
  - ✅ .specify/templates/tasks-template.md
  - ✅ .specify/templates/plan-template.md (no change required)
  - ✅ .specify/templates/spec-template.md (no change required)
- Follow-up TODOs: None
-->

# Expense Manager Constitution

## Core Principles

### I. Layered Architecture & Clear Boundaries

- Controllers MUST be thin: request validation + delegation only.
- Business rules MUST live in the service layer.
- Repositories MUST be limited to persistence concerns (queries, transactions, mapping).
- Utilities (e.g., Excel parsing helpers) MUST be deterministic and side-effect free where practical.

Rationale: Clear boundaries keep the backend maintainable and make service-layer testing reliable.

### II. Deterministic Parsing & Data Integrity

- Given the same input statement, parsing MUST produce the same persisted transactions.
- Deduplication rules are part of the data contract and MUST be preserved when refactoring.
- Data mutations MUST be explicit and traceable (no hidden background jobs).
- Database schema changes MUST be applied via Flyway migrations under `src/main/resources/db/migration/`.

Rationale: This is a personal finance system; incorrect parsing or duplicate data defeats the product.

### III. Unit Tests for Service Layer (NON-NEGOTIABLE)

- Every public service-layer method MUST have unit tests.
- Unit tests MUST be fast and isolated: no network, no real PostgreSQL, no filesystem.
- Use JUnit 5 + Mockito for service tests.
- Parsing-related code paths MUST include tests for empty files, missing sheets, invalid dates,
  invalid numeric values, and both DB-level + in-batch deduplication.

Quality bar: Aim for >=70% line coverage of the service layer and increase it over time.

### IV. Integration Tests for REST APIs (NON-NEGOTIABLE)

- Every REST endpoint MUST have at least one integration test that exercises the controller
  through HTTP (status + response shape).
- Endpoints that persist or mutate data MUST have integration tests that verify database
  side effects.
- Include negative-path tests for invalid requests and missing resources.

Implementation guidance: Prefer `@SpringBootTest` + MockMvc for controller integration tests.

### V. Keep It Simple & Observable

- Prefer small, readable changes over clever abstractions.
- Log important backend events (uploads, parsing failures, categorization decisions) with
  enough context to debug.
- Logs MUST NOT include full statement contents or sensitive user data beyond what is needed
  to diagnose issues.

## Technology & Architecture

- Backend: Java + Spring Boot.
- Frontend: React 18 + Vite.
- Database: PostgreSQL (development via Docker Compose).
- Excel parsing: Apache POI.

Architectural constraints:

- Keep the controller/service/repository split intact.
- Prefer DTOs at API boundaries; avoid leaking persistence concerns into controllers.
- Treat migrations as the source of truth for schema evolution.

## Development Workflow & Quality Gates

- A change is not “done” until required tests exist and pass.
- Backend changes MUST keep `mvn test` green.
- Any change to a controller endpoint MUST include/adjust controller integration tests.
- Any change to service logic MUST include/adjust service unit tests.
- Any schema-affecting change MUST include a new Flyway migration.

## Governance

This constitution supersedes other development practices in this repository.

Amendments:

- Any amendment MUST update this file and keep the Sync Impact Report accurate.
- Versioning follows SemVer:
  - MAJOR for backward-incompatible governance/principle removals or redefinitions.
  - MINOR for adding a new principle/section or materially expanding guidance.
  - PATCH for clarifications and non-semantic wording changes.

Compliance expectations:

- Plans (`plan.md`) MUST include a Constitution Check section.
- Reviews MUST verify compliance with the testing principles (service unit tests + REST API
  integration tests) when applicable.

Runtime guidance: See `CLAUDE.md` and `SPEC.md` for project overview and operational commands.

**Version**: 1.0.0 | **Ratified**: 2026-04-13 | **Last Amended**: 2026-04-13
