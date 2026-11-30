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

## Frontend

OpsFlow includes a React frontend built with Vite and served through Nginx.

### Features

- JWT authentication and session management.
- Work order dashboard with status counters.
- Work order creation, assignment and lifecycle management.
- Role-based actions.
- Search and status filtering.
- Responsive layout and API error handling.

### Running the full application

After configuring the environment variables described in the setup section, run:

```bash
docker compose up -d --build
```

| Service | Address |
|---|---|
| Web application | http://localhost:3000 |
| REST API | http://localhost:8080 |
| Swagger UI (development profile) | http://localhost:8080/swagger-ui.html |

Nginx serves the frontend assets and forwards API requests to Spring Boot through the internal Docker network.

### Frontend development

On Docker Desktop, the Vite development server can run inside a Linux container:

```powershell
docker run --rm -it `
    --name opsflow-frontend-dev `
    -p 127.0.0.1:5173:5173 `
    -v "${PWD}/frontend:/app" `
    -v opsflow_frontend_modules:/app/node_modules `
    -w /app `
    node:26-bookworm-slim `
    sh -c "npm ci && npm run dev -- --host 0.0.0.0"
```

The backend must be running on port 8080.

### Frontend limitations

- Authentication tokens are stored in memory.
- Reloading the application requires signing in again.
- Search and filtering are performed client-side.
- Authorization is enforced by the backend.
- CI validates frontend linting and compilation. Automated browser tests are not yet included.