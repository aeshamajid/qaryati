# Qaryati

Palestinian Villages Knowledge Platform - Advanced Software Engineering, Fall 2026.

Qaryati is a Spring Boot REST API that documents Palestinian villages: their names, location,
population, history, landmarks, cultural heritage, economy and facilities. Every piece of content is
linked to a source and goes through a verification workflow before it is considered verified.

## Tech Stack

- Java 21, Spring Boot 4 (Web MVC, Data JPA, Security, Validation, Cache)
- PostgreSQL 17 (Docker), schema managed by Flyway
- JUnit 5, MockMvc and Spring Security Test for automated tests
- k6 for performance testing, Apidog for API testing

## Running Locally

### 1. Prerequisites

- Java 21
- Docker Desktop
- (Optional) [k6](https://grafana.com/docs/k6/latest/set-up/install-k6/) for performance tests

### 2. Configure the environment

Create a `.env` file in the project root. It is ignored by git, so never commit it.

```properties
QARYATI_DB_PASSWORD=<choose a database password>
```

### 3. Start the database

```bash
docker compose up -d
```

PostgreSQL runs on port **5433**. Flyway creates the schema when the application starts.

### 4. Create the first administrator

On startup, if the `users` table is empty and these **environment variables** are set,
the application creates the first `ADMIN` account. They must be real environment variables, not
entries in `.env`:

```bash
# Git Bash / Linux / macOS
export QARYATI_ADMIN_EMAIL=admin@example.com
export QARYATI_ADMIN_PASSWORD=<strong password>

# PowerShell
$env:QARYATI_ADMIN_EMAIL = "admin@example.com"
$env:QARYATI_ADMIN_PASSWORD = "<strong password>"
```

The administrator can then create `EDITOR` and `REVIEWER` accounts through `POST /api/v1/users`.

### 5. Run the application

```bash
./mvnw spring-boot:run
```

The API is available at <http://localhost:8081>.

### 6. Load sample data (optional)

```bash
docker exec -i qaryati-postgres psql -U qaryati_user -d qaryati_db < scripts/dev-seed-content.sql
```

This adds a governorate, a source and a village for manual testing. It is not a Flyway migration.

## Running the Tests

Integration tests use a separate database, `qaryati_test_db`. Create it once:

```bash
docker exec qaryati-postgres psql -U qaryati_user -d qaryati_db -c "CREATE DATABASE qaryati_test_db;"
```

If your database is not on port 5433, add `QARYATI_TEST_DB_URL=jdbc:postgresql://localhost:<port>/qaryati_test_db` to `.env`.

```bash
./mvnw test
```

The suite contains **255 tests** (unit, web-layer, security and integration tests). Tests always run with an
English locale (configured in `pom.xml`), so they also pass on machines whose default locale is Arabic.

## API Overview

All endpoints are under `/api/v1`. Authentication is HTTP Basic (email and password).

| Area | Endpoints | Access |
|---|---|---|
| Reference data | `governorates`, `sources` | Public read |
| Villages | `villages`, `village-names`, `nearby-places` | Public read, authenticated write |
| Village content | `villages/{villageId}/` `population-records`, `history`, `historical-events`, `landmarks`, `cultural-heritage`, `economic-activities`, `facilities` | Public read, `ADMIN`/`EDITOR` create and update, `ADMIN` delete |
| Verification | `verification-reviews` | `ADMIN`, `REVIEWER` |
| Data conflicts | `data-conflicts` | `ADMIN`/`EDITOR` report, `ADMIN`/`REVIEWER` review and resolve |
| Administration | `users`, `audit-logs` | `ADMIN` |
| Integration | `geocoding` | `ADMIN`, `EDITOR` |

All errors share one JSON format (`status`, `error`, `message`, `path`, `fieldErrors`), including 401 and 403 responses.

The complete API (66 operations) is described in [docs/api/qaryati-openapi.yaml](docs/api/qaryati-openapi.yaml).
To test it in Apidog, choose **Import → OpenAPI/Swagger**, select this file, set the environment base URL to
`http://localhost:8081` and add Basic Auth credentials for protected endpoints.

## Documentation

| Document | Content |
|---|---|
| [Village content modules](docs/content-modules.md) | Data model, REST API, access rules, verification and testing of the seven content modules |
| [Security, verification, conflicts and audit](docs/security-and-verification.md) | Authentication, roles, user management, verification reviews, data conflicts, audit logs and error handling |
| [OpenAPI specification](docs/api/qaryati-openapi.yaml) | Every endpoint with parameters, request bodies and responses (importable into Apidog) |
| [Initial database ERD](docs/initial-database-erd.pdf) | Entity-relationship diagram of the database |

### Architecture Decision Records

| ADR | Decision |
|---|---|
| [ADR-001](docs/adr/ADR-001-geocoding-provider.md) | Geocoding provider abstraction with Nominatim (OpenStreetMap) as the first provider |
| [ADR-002](docs/adr/ADR-002-geocoding-resilience.md) | Timeouts, retry, caching and rate limiting for the geocoding integration |
| [ADR-003](docs/adr/ADR-003-performance-testing.md) | k6 for load and performance testing |

## Geocoding Integration

`GET /api/v1/geocoding?villageName=...&governorateName=...` returns the coordinates of a Palestinian
village from Nominatim. The integration is built behind a `GeocodingProvider` interface and includes:

- connection timeout (2 s) and read timeout (3 s)
- one retry on connection failures (`@Retryable`)
- caching of results (`@Cacheable`), so repeated lookups do not call Nominatim
- a rate limiter that allows at most one request per second, following the Nominatim usage policy

## Performance Results

Measured with k6 on the local development environment (up to 5 virtual users, 2 minutes per test).

| Test | Requests | Failures | Avg | p(95) | Threshold p(95) |
|---|---:|---:|---:|---:|---:|
| [Read](performance/read-test-results.md): governorates and sources, public | 922 | 0% | 6.72 ms | 14.68 ms | < 500 ms ✓ |
| [Write](performance/write-test-results.md): create, update and delete content, Basic Auth | 1,459 | 0% | 121.20 ms | 165.17 ms | < 500 ms ✓ |
| [Geocoding](performance/geocoding-test-results.md): single request through Apidog | 1 | 0% | 1.07 s | - | - |

Writes are slower mainly because Basic Auth verifies the BCrypt password hash on every request and
each change is also written to the audit log. See the result files for details.

```bash
k6 run performance/read-test.js
k6 run -e ADMIN_EMAIL=<admin email> -e ADMIN_PASSWORD=<admin password> performance/write-test.js
```

## Team

| Member | Area |
|---|---|
| Aesha | Project setup, database, villages, village names, nearby places |
| Seba | Village content modules, content verification and audit |
| Shahd | Security, users, verification reviews, data conflicts, error handling |
| Shereen | Geocoding integration, performance testing, API testing, ADRs |
