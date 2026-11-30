# OpsFlow

[![OpsFlow CI](https://github.com/xesgan/opsflow/actions/workflows/ci.yml/badge.svg)](https://github.com/xesgan/opsflow/actions/workflows/ci.yml)

**Work Order Management System**

OpsFlow is a full-stack application for managing internal operational work orders, from creation and assignment to resolution and closure. It is a backend engineering portfolio project focused on domain logic, REST API design, persistence, security, automated testing and reproducible delivery.

## Application screenshots

### Work order dashboard

![OpsFlow dashboard with demonstration work orders](docs/screenshots/dashboard.png)

### Work order detail

![OpsFlow work order details](docs/screenshots/work-order-detail.png)

### Authentication

![OpsFlow login screen](docs/screenshots/login.png)

## Features

- Work order creation, assignment and lifecycle management.
- JWT authentication and role-based authorization.
- React dashboard with status counters, search and filtering.
- PostgreSQL persistence and versioned Flyway migrations.
- Request validation and centralized error handling.
- Swagger/OpenAPI documentation, health checks and operational logging.
- Automated backend tests, continuous integration and containerized delivery.

## Technology stack

| Area | Technologies |
|---|---|
| Backend | Java 25, Spring Boot 4.1.1 |
| Security | Spring Security, JWT, BCrypt |
| Persistence | PostgreSQL 16, JPA, Hibernate, Flyway |
| Frontend | React, JavaScript, Vite, CSS |
| API | REST, OpenAPI, Swagger |
| Testing | JUnit, Mockito, MockMvc, Testcontainers |
| Observability | Spring Boot Actuator, SLF4J |
| Infrastructure | Docker, Docker Compose, Nginx |
| Build & CI | Maven, npm, ESLint, GitHub Actions |

## Architecture

```mermaid
flowchart TD
    Browser[Web browser] --> Nginx[Nginx]
    Nginx --> React[React static assets]
    Nginx -->|REST API| Security[Spring Security / JWT]
    Security --> Controller[REST controllers]
    Controller --> Service[Application services]
    Service --> Domain[Domain entities]
    Service --> Repository[JPA repositories]
    Repository --> Database[(PostgreSQL)]
    Flyway -->|Schema migrations| Database
```

Controllers handle HTTP requests, validation and response mapping. Services coordinate application operations and transaction boundaries. Domain entities enforce business rules and valid state transitions. Repositories manage persistence, while DTOs define public API contracts. Spring Security authenticates requests and enforces authorization.

Nginx serves the compiled React application and proxies API requests to Spring Boot through the internal Docker network. The backend remains responsible for authorization and business rules.

## Work order lifecycle

```mermaid
stateDiagram-v2
    [*] --> OPEN
    OPEN --> ASSIGNED: Assign
    ASSIGNED --> IN_PROGRESS: Start
    IN_PROGRESS --> RESOLVED: Resolve
    RESOLVED --> CLOSED: Close
    RESOLVED --> IN_PROGRESS: Reopen
    OPEN --> CANCELLED: Cancel
    ASSIGNED --> CANCELLED: Cancel
    IN_PROGRESS --> CANCELLED: Cancel
    CLOSED --> [*]
    CANCELLED --> [*]
```

Invalid state transitions return HTTP 409 Conflict.

### Roles and permissions

| Operation | USER | SUPERVISOR | ADMIN |
|---|---|---|---|
| View and create orders | Yes | Yes | Yes |
| Assign | No | Yes | Yes |
| Start and resolve | Yes | Yes | Yes |
| Close, cancel and reopen | No | Yes | Yes |

Supervisors and administrators currently share the same operational permissions.

## Getting started

Requirements: Git, Docker and Docker Compose. Java, Maven and Node.js are not required on the host for the containerized application.

### 1. Clone the repository

```bash
git clone https://github.com/xesgan/opsflow.git
cd opsflow
```

### 2. Configure environment variables

Copy `.env.example` to `.env`:

```bash
cp .env.example .env
```

On Windows PowerShell:

```powershell
Copy-Item .env.example .env
```

Edit the file for a local demonstration:

```dotenv
DB_PASSWORD=CHANGE_ME
JWT_SECRET=REPLACE_WITH_GENERATED_SECRET
SPRING_PROFILES_ACTIVE=dev
DEV_USER_PASSWORD=CHANGE_ME
DEV_SUPERVISOR_PASSWORD=CHANGE_ME
DEV_ADMIN_PASSWORD=CHANGE_ME
```

Replace all placeholders with your own values. The JWT secret must be a Base64-encoded key containing at least 32 random bytes. Generate one using OpenSSL:

```bash
openssl rand -base64 32
```

Or Windows PowerShell:

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
[Convert]::ToBase64String($bytes)
$rng.Dispose()
```

Never commit `.env` or use development credentials in production.

### 3. Start the application

```bash
docker compose up -d --build
```

Flyway automatically creates and migrates the database schema.

| Service | Address |
|---|---|
| Web application | http://localhost:3000 |
| REST API | http://localhost:8080 |
| Swagger UI (dev profile) | http://localhost:8080/swagger-ui/index.html |
| OpenAPI (dev profile) | http://localhost:8080/v3/api-docs |
| PostgreSQL | localhost:5432 |

### Development accounts

The `dev` profile enables Swagger and seeds development accounts when their passwords are configured.

| Username | Role | Password variable |
|---|---|---|
| user | USER | DEV_USER_PASSWORD |
| supervisor | SUPERVISOR | DEV_SUPERVISOR_PASSWORD |
| admin | ADMIN | DEV_ADMIN_PASSWORD |

Passwords are stored as BCrypt hashes. Existing accounts are not automatically updated when environment variables change.

## API reference

All work order endpoints require a valid Bearer token.

| Method | Endpoint | Purpose |
|---|---|---|
| POST | /api/auth/login | Authenticate |
| GET | /api/work-orders | List orders |
| GET | /api/work-orders/{id} | Retrieve order |
| POST | /api/work-orders | Create order |
| PATCH | /api/work-orders/{id}/assignment | Assign |
| PATCH | /api/work-orders/{id}/inprogress | Start |
| PATCH | /api/work-orders/{id}/resolve | Resolve |
| PATCH | /api/work-orders/{id}/close | Close |
| PATCH | /api/work-orders/{id}/cancel | Cancel |
| PATCH | /api/work-orders/{id}/reopen | Reopen |

The API uses structured ProblemDetail error responses: 400 for invalid requests, 401 for missing or invalid authentication, 403 for insufficient permissions, 404 for missing orders, 409 for invalid transitions and 500 for unexpected errors.

## Testing and CI

The backend has 68 automated tests covering domain logic, services, controllers, security and database integration. Testcontainers provides an isolated PostgreSQL 16 instance for integration tests.

With Java 25 and Docker running:

```bash
./mvnw clean verify
```

On Windows:

```powershell
.\mvnw.cmd clean verify
```

Frontend checks from the `frontend` directory with Node.js 26:

```bash
npm ci
npm run lint
npm run build
```

GitHub Actions runs backend tests and frontend checks on pushes to main and pull requests targeting main. A clean Docker installation, Flyway V3 migration and application workflow were validated locally on November 30, 2026.

## Observability

The backend exposes detail-free health responses at:

| Endpoint | Purpose |
|---|---|
| /actuator/health | Overall health |
| /actuator/health/liveness | Application liveness |
| /actuator/health/readiness | Application and database readiness |

Access these endpoints directly on port 8080. Work order operation logs include order identifiers without intentionally logging credentials, tokens or request payloads.

```bash
docker compose logs -f app
```

## Docker management

```bash
docker compose ps
docker compose logs -f
docker compose stop
docker compose down
```

PostgreSQL data persists in a Docker volume. **Warning:** `docker compose down -v` deletes the database volume and its stored data.

## Frontend development

On Docker Desktop, Vite can run inside a Linux container. From the repository root in PowerShell:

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

The backend must be running on port 8080. The development frontend is available at http://localhost:5173.

## Scope and limitations

OpsFlow is a functional MVP for local demonstrations and backend engineering practice, not a production-ready enterprise system.

- Tokens are held in memory; page reload requires signing in again.
- Refresh tokens, token revocation, registration and user administration are not implemented.
- Assignments use a text field, not a user relationship.
- Orders are not restricted by individual ownership.
- Search and filtering are client-side.
- Automated browser tests and explicit optimistic locking are not implemented.
- Production deployment, TLS and external secret management are outside the current scope.

Future improvements include user management, ownership and assignment relationships, server-side pagination and filtering, audit history, concurrency control, refresh tokens, automated browser tests and production deployment.

## Development approach

The project was built incrementally through vertical slices, using GitHub issues, feature branches, pull requests and continuous integration. Its objective is to explore the complete backend application lifecycle, from domain modeling and persistence to security, testing, observability and containerized delivery.
