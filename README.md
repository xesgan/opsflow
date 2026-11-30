# OpsFlow
[![OpsFlow CI](https://github.com/xesgan/opsflow/actions/workflows/ci.yml/badge.svg)](https://github.com/xesgan/opsflow/actions/workflows/ci.yml)

Backend application for managing internal work orders.

## Current Status

Project setup initialized. Feature implementation has not started yet.

## First Vertical Slice

Create a WorkOrder, persist it and retrieve it by ID.

## Tech Stack

Java 25
Spring Boot
PostgreSQL
Maven

## Running OpsFlow with Docker

### Prerequisites

- Docker
- Docker Compose

Java and Maven are not required on the host machine.

### Getting started

1. Clone the repository.
2. Copy `.env.example` to `.env`.
3. Configure the database password and a Base64-encoded JWT secret of at least 32 bytes.
4. For local demonstrations, enable the `dev` profile and configure the development user passwords.
5. Build and start the application:

```bash
docker compose up -d --build
```

### API documentation

When the `dev` profile is enabled:

- Swagger UI: http://localhost:8080/swagger-ui/index.html
- OpenAPI: http://localhost:8080/v3/api-docs

### Useful commands

```bash
docker compose ps
docker compose logs -f app
docker compose stop
docker compose down
```

PostgreSQL data is stored in a persistent Docker volume. Removing containers does not delete database records.

**Warning:** `docker compose down -v` removes the database volume and its stored data.

Development credentials must never be used in production. Do not commit the `.env` file.

## Testing

OpsFlow includes unit, controller, security and integration tests.

Integration tests use Testcontainers to start an isolated PostgreSQL 16 instance and verify the application against a real database.

### Requirements

- Java 25
- Docker running

### Run all tests

```bash
./mvnw clean verify
```

On Windows:

```powershell
.\mvnw.cmd clean verify
```

Integration tests do not require a running OpsFlow instance, development database or local credentials. Testcontainers manages the temporary database lifecycle automatically.