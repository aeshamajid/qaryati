# Qaryati

Palestinian Villages Knowledge Platform - Advanced Software Engineering, Fall 2026.

Qaryati is a Spring Boot REST API that documents Palestinian villages: their names, location,
population, history, landmarks, cultural heritage, economy and facilities. Village and content records can be
linked to documented sources. Supported record types go through a verification workflow.

## Tech Stack

- Java 21, Spring Boot 4 (Web MVC, Data JPA, Security, Validation, Cache)
- Maven
- PostgreSQL 17, schema managed by Flyway
- Docker and Docker Compose
- JUnit 5, MockMvc and Spring Security Test for automated tests
- k6 for performance testing, Apidog for API testing

## Running with Docker

### 1. Prerequisites

- Git
- Docker Desktop or Docker Engine
- Docker Compose
- (Optional) [k6](https://grafana.com/docs/k6/latest/set-up/install-k6/) for performance tests

### 2. Clone the repository

```bash
git clone https://github.com/aeshamajid/qaryati.git
cd qaryati
```

### 3. Configure the environment

Create a `.env` file in the project root using `.env.example` as a template.

Windows PowerShell:

```powershell
Copy-Item .env.example .env
```

Git Bash / Linux / macOS:

```bash
cp .env.example .env
```

Configure the following variables:

```properties
QARYATI_DB_PASSWORD=your_database_password
QARYATI_ADMIN_EMAIL=admin@qaryati.com
QARYATI_ADMIN_PASSWORD=your_admin_password
```

Replace the example passwords with secure passwords.

The `.env` file is ignored by Git. Never commit real credentials.

Docker Compose passes the required environment variables to the application and database containers.

### 4. Build and start the application

```bash
docker compose up --build -d
```

Docker Compose starts both the Spring Boot application and PostgreSQL.

The application waits for the database health check before starting.

Flyway automatically creates and updates the database schema.

### 5. Initial administrator

On startup, if the `users` table is empty and administrator credentials are provided,
the application creates the first `ADMIN` account.

The administrator can then create `EDITOR` and `REVIEWER` accounts through `POST /api/v1/users`.

### 6. Service ports

| Service | Host Port | Container Port |
|---|---|---|
| Spring Boot | 8081 | 8081 |
| PostgreSQL | 5433 | 5432 |

The API is available at <http://localhost:8081>.

Base API URL:

```text
http://localhost:8081/api/v1
```

### 7. Check service status

```bash
docker compose ps
```

View application logs:

```bash
docker compose logs -f app
```

### 8. Verify the application

Public endpoint:

```bash
curl http://localhost:8081/api/v1/villages
```

Protected endpoint:

```bash
curl -u admin@qaryati.com http://localhost:8081/api/v1/users
```

Use the configured administrator email and password.

On Windows PowerShell, use `curl.exe` instead of `curl`.

### 9. Stop the application

```bash
docker compose down
```

Database data is preserved in a named Docker volume.

Do not use `docker compose down -v` unless you intentionally want to delete the database data.

## Running Locally

For local development without running Spring Boot inside Docker, Java 21 is required.

Stop the Docker application container if it is running:

```bash
docker compose stop app
```

Start only PostgreSQL:

```bash
docker compose up -d db
```

PostgreSQL runs on port **5433**. Flyway creates the schema when the application starts.

The database password is configured through the `.env` file.

### Create the first administrator locally

When running the application outside Docker, administrator credentials must be provided as actual environment variables because the bootstrap administrator reads them from the process environment.

Git Bash / Linux / macOS:

```bash
export QARYATI_ADMIN_EMAIL=admin@example.com
export QARYATI_ADMIN_PASSWORD='<strong password>'
```

PowerShell:

```powershell
$env:QARYATI_ADMIN_EMAIL = "admin@example.com"
$env:QARYATI_ADMIN_PASSWORD = "<strong password>"
```

For IntelliJ IDEA, configure these variables in the application Run Configuration if initial administrator creation is required.

### Run the application

Run the Spring Boot application using IntelliJ IDEA or Maven.

Git Bash / Linux / macOS:

```bash
./mvnw spring-boot:run
```

Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

Do not run the Docker application and the local application simultaneously on port 8081.

## Load Sample Data (Optional)

For the real village dataset, see [Real Village Dataset](#real-village-dataset). The sample dataset is intended for development and testing only.

Git Bash / Linux / macOS:

```bash
docker exec -i qaryati-postgres psql -U qaryati_user -d qaryati_db < scripts/dev-seed-content.sql
```

Windows PowerShell:

```powershell
Get-Content scripts/dev-seed-content.sql -Raw | docker exec -i qaryati-postgres psql -U qaryati_user -d qaryati_db
```

This adds a governorate, a source and a village for manual testing. It is not a Flyway migration.

## Running the Tests

Integration tests use a separate database, `qaryati_test_db`.

Make sure PostgreSQL is running:

```bash
docker compose up -d db
```

Create the test database once, if it does not already exist:

```bash
docker compose exec db psql -U qaryati_user -d postgres -c "CREATE DATABASE qaryati_test_db;"
```

If your database is not on port 5433, add
`QARYATI_TEST_DB_URL=jdbc:postgresql://localhost:<port>/qaryati_test_db` to `.env`.

Git Bash / Linux / macOS:

```bash
./mvnw clean verify
```

Windows PowerShell:

```powershell
$env:QARYATI_TEST_DB_URL = "jdbc:postgresql://localhost:5433/qaryati_test_db"
.\mvnw.cmd clean verify
```

Adjust the port if your local database configuration uses a different port.

The integrated test suite contains **299 tests** (unit, web-layer, security and integration tests).

Tests always run with an English locale (configured in `pom.xml`), so they also pass on machines whose default locale is Arabic.


## Docker Verification Results

The Docker setup was verified successfully:

- Spring Boot and PostgreSQL running in separate containers.
- Successful startup using an existing database.
- Successful startup using a fresh, empty database before the geocoding integration merge.
- All 17 Flyway migrations applied successfully.
- Automatic initial administrator creation.
- Successful public API requests.
- Successful authenticated API requests.
- Successful Docker rebuild and startup after the geocoding integration merge.
- Successful Docker rebuild and startup after the core audit and verification improvements.
- Successful external geocoding API request from inside Docker.
- All 299 automated tests passed on the integrated develop branch.
- Zero test failures, errors, or skipped tests.
- Final integration test on a fresh clone of `develop`: empty database, 17 migrations, initial administrator, real dataset seed, public and authenticated requests, `X-Request-ID`, and all 299 tests passed.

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

All errors share one JSON format (`timestamp`, `status`, `error`, `message`, `path`, `fieldErrors`), including 401 and 403 responses.

The complete API (66 operations) is described in [docs/api/qaryati-openapi.yaml](docs/api/qaryati-openapi.yaml).

To test it in Apidog, choose **Import → OpenAPI/Swagger**, select this file, set the environment base URL to
`http://localhost:8081` and add Basic Auth credentials for protected endpoints.

## Core Audit and Verification

The Core and Village Management module reuses the shared `ContentAuditor` component to record supported changes:

- Village creation, update and deletion.
- Alternative village name creation.
- Nearby place creation.
- Previous and updated data snapshots for village updates.
- Previous data snapshots for village deletion.
- Acting user and operation timestamp.

Village updates reset the verification status to `PENDING`, ensuring that modified information requires another review.

Audit operations participate in service-level transactions. Automated integration tests verify audit records, actor identification, data snapshots and verification status changes using PostgreSQL.

## Documentation

| Document | Content |
|---|---|
| [Village content modules](docs/content-modules.md) | Data model, REST API, access rules, verification and testing of the seven content modules |
| [Data quality](docs/data-quality.md) | Missing and conflicting data strategy, validation rules and the real dataset review |
| [Security, verification, conflicts and audit](docs/security-and-verification.md) | Authentication, roles, user management, verification reviews, data conflicts, audit logs and error handling |
| [Security and operational decisions](docs/security-decisions.md) | Authentication, token lifetime, CSRF, CORS, rate limiting, HTTPS, configuration environments and logging decisions |
| [OpenAPI specification](docs/api/qaryati-openapi.yaml) | Every endpoint with parameters, request bodies and responses (importable into Apidog) |
| [Software architecture and engineering decisions](docs/architecture.md) | Architecture diagrams, module boundaries, technology stack, design alternatives and engineering trade-offs |
| [Initial database ERD](docs/initial-database-erd.pdf) | Original database design baseline |
| [Final database ERD](docs/final-database-erd.pdf) | Implemented database schema after Flyway migration V30 |

### Architecture Decision Records

| ADR | Decision |
|---|---|
| [ADR-001](docs/adr/ADR-001-geocoding-provider.md) | Geocoding provider abstraction with Nominatim (OpenStreetMap) as the first provider |
| [ADR-002](docs/adr/ADR-002-geocoding-resilience.md) | Timeouts, retry, caching and rate limiting for the geocoding integration |
| [ADR-003](docs/adr/ADR-003-performance-testing.md) | k6 for load and performance testing |
| [ADR-004](docs/adr/ADR-004-authentication-check-caching.md) | Caching successful BCrypt password checks for HTTP Basic (performance optimization) |

## Geocoding Integration

`GET /api/v1/geocoding?villageName=...&governorateName=...` returns the coordinates of a Palestinian
village from Nominatim. The integration is built behind a `GeocodingProvider` interface and includes:

- connection timeout (2 s) and read timeout (3 s)
- one retry on connection failures, timeouts and 5xx responses (`@Retryable`); 429 is not retried
- caching of results (`@Cacheable`, Caffeine: 1,000 entries, 24 hours), so repeated lookups do not
  call Nominatim; "not found" is not cached
- a rate limiter that allows at most one request per second, following the Nominatim usage policy
- governorate matching by geography: a result must lie inside the governorate boundary, so a village
  with the same name in another governorate (for example برقة in Ramallah) is never returned
- `503 Service Unavailable` when Nominatim cannot be reached or fails after the retry

## Performance Results

Measured with k6 on the local development environment (up to 5 virtual users, 2 minutes per test).

| Test | Requests | Failures | Avg | p(95) | Threshold p(95) |
|---|---:|---:|---:|---:|---:|
| [Read](performance/read-test-results.md): governorates and sources, public | 922 | 0% | 6.72 ms | 14.68 ms | < 500 ms ✓ |
| [Write](performance/write-test-results.md): create, update and delete content, Basic Auth | 1,459 | 0% | 121.20 ms | 165.17 ms | < 500 ms ✓ |
| [Geocoding](performance/geocoding-test-results.md): five dataset villages and a same-name village, real Nominatim | 9 | 0% | about 1 s (cached: 0.01 s) | - | - |
| [Village search](performance/village-search-test-results.md): list, search by name, sort and filter, public | 1,344 | 0% | 14.21 ms | 27.76 ms | < 500 ms ✓ |

The Read, Write and Geocoding rows were measured before the optimization below. The Village search row was measured on 2026-12-01 on the final integrated code.
### Performance Optimization

Profiling showed that BCrypt password verification, which Basic Auth runs on every request, took
98–100% of the request-thread CPU time for authenticated requests. Successful checks are now cached
for 5 minutes ([ADR-004](docs/adr/ADR-004-authentication-check-caching.md)).

Final measurements on 2026-11-30, on the integrated code including all team changes. The same
machine, data and scripts were used before and after:

| Test | Metric | Before | After |
|---|---|---:|---:|
| [Authentication overhead](performance/auth-overhead-test.js) (10 VUs, 30 s) | Avg / p95 | 148.14 / 200.37 ms | 4.84 / 9.93 ms |
| | Throughput | 68 requests/s | 1,999 requests/s |
| [Write](performance/write-test.js) (5 VUs, 2 min) | Avg / p95 | 84.78 / 93.63 ms | 8.60 / 13.43 ms |
| | Error rate | 0% | 0% |

The full analysis is in [performance/optimization-results.md](performance/optimization-results.md).

```bash
k6 run performance/read-test.js
k6 run -e ADMIN_EMAIL=<admin email> -e ADMIN_PASSWORD=<admin password> performance/write-test.js
k6 run -e ADMIN_EMAIL=<admin email> -e ADMIN_PASSWORD=<admin password> performance/auth-overhead-test.js
```

## Security Note

The provided Docker configuration is intended for local development and project demonstration.
Production deployment requires additional security hardening, including HTTPS and restricted database access.

Never commit real credentials or the `.env` file.

## Team

| Member | Area |
|---|---|
| Aesha | Project setup, database design, villages, village names, nearby places, Dockerization, architecture documentation, final ERD, pagination, core audit improvements, dataset processing, database seeding and coordinate integration |
| Seba | Village content modules, content verification and audit, real village data and source collection, data quality review and final integration testing |
| Shahd | Security, users, verification reviews, data conflicts, error handling |
| Shereen | Geocoding integration, performance testing, API testing, ADRs, real village data and source collection |

## Real Village Dataset

Qaryati includes an initial dataset covering five Palestinian villages in Nablus Governorate: Asira ash-Shamaliya, Sebastia, Awarta, Burqa, and Jamma'in.

The dataset covers village identity, alternative names where available, geographical information, population records, history, historical events, landmarks, cultural heritage, economic activities, public facilities, nearby places, and source references.

The real village data and source references were collected by Seba and Shereen. Aesha consolidated, structured and processed the collected data, prepared the SQL seed script, integrated the dataset into the database, and tested its accessibility through the REST API.

### Loading the Dataset

After starting the Docker containers, run:

```powershell
docker cp scripts/seed-real-data.sql qaryati-postgres:/tmp/seed-real-data.sql
docker exec qaryati-postgres psql -U qaryati_user -d qaryati_db -v ON_ERROR_STOP=1 -f /tmp/seed-real-data.sql
```

The seed script uses transactions and duplicate-prevention conditions. Existing coordinates are preserved.

### Data Quality and Limitations

- Imported records remain pending independent verification.
- Coordinates are obtained from OpenStreetMap contributors through Nominatim.
- Coordinate provenance is documented in the seed script.
- Geocoding filters results by country and settlement type, and checks the governorate geographically against its OpenStreetMap boundary. Nominatim does not return governorate names for these villages. عصيرة الشمالية is not mapped as a village in OpenStreetMap, so geocoding returns 404 for it.
- Ambiguous village names require manual geographical validation.
- Direct SQL seeding bypasses application-level auditing and validation.
- The current database schema uses one location source reference for geographical information. Coordinate-specific provenance is therefore documented separately in the seed script.

### Testing

After the final integration of all team branches, all 299 automated tests passed with zero failures, errors, or skipped tests. Geocoding was also manually tested for all five villages.