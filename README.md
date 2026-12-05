# Qaryati

Palestinian Villages Knowledge Platform - Advanced Software Engineering, Fall 2026.

Qaryati is a Spring Boot REST API that documents Palestinian villages: their names, location,
population, history, landmarks, cultural heritage, economy and facilities. Village and content records can be
linked to documented sources. Supported record types go through a verification workflow.

## Table of Contents

- [Tech Stack](#tech-stack)
- [Running with Docker](#running-with-docker)
- [Running Locally](#running-locally)
- [Load Sample Data](#load-sample-data-optional)
- [Running the Tests](#running-the-tests)
- [Docker Verification Results](#docker-verification-results)
- [API Overview](#api-overview)
- [Village Search and Content Design](#village-search-and-content-design)
- [Core Audit and Verification](#core-audit-and-verification)
- [Documentation](#documentation)
- [Architecture Decision Records](#architecture-decision-records)
- [Geocoding Integration](#geocoding-integration)
- [Performance Results](#performance-results)
- [Security Note](#security-note)
- [Team](#team)
- [Real Village Dataset](#real-village-dataset)
- [Final Integration Improvements](#final-integration-improvements---2026-12-05)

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

The integrated test suite contains **305 tests** (unit, web-layer, security and integration tests).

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
- All 299 automated tests passed on the earlier integrated develop branch; the final regression suite passed 305 tests.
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

API contract testing covered all 66 operations with zero schema mismatches in the documented run.

The complete API (66 operations) is described in [docs/api/qaryati-openapi.yaml](docs/api/qaryati-openapi.yaml).

To test it in Apidog, choose **Import → OpenAPI/Swagger**, select this file, set the environment base URL to
`http://localhost:8081` and add Basic Auth credentials for protected endpoints.

## Village Search and Content Design

Village search uses JPA Specifications with partial, case-insensitive matching, governorate and verification-status filters, configurable sorting and standardized pagination. The maximum page size is 100. Historical and alternative names are included through a correlated EXISTS subquery.

The seven content modules share `VillageContent`, `VillageGuard` and `ContentAuditor`. Population records have a database uniqueness constraint, with concurrent duplicates mapped to HTTP 409. Content updates reset verification to `PENDING`. See [content module documentation](docs/content-modules.md) for the detailed rules and tests.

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
| [API contract testing results](docs/api/api-test-results.md) | Coverage of all 66 documented operations and response schema validation |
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
  with the same name in another governorate (for example برقة in Ramallah) is excluded by the geographic filter
- `503 Service Unavailable` when Nominatim cannot be reached or fails after the retry

## Performance Results

The authentication optimization uses a bounded cache (1,000 entries, five-minute expiry) of successful BCrypt checks with HMAC-SHA256 credential fingerprints and a random per-process key. Users are loaded from the database on every request; failed checks are not cached, and password changes invalidate cached checks. Integration tests cover account deactivation, role changes, password changes and stateless request handling.

Load tests were measured with k6 on the local development environment (up to 5 virtual users, 2 minutes per test). Geocoding was tested separately against the live provider.

| Test | Requests | Failures | Avg | p(95) | Threshold p(95) |
|---|---:|---:|---:|---:|---:|
| [Read](performance/read-test-results.md): governorates and sources, public | 922 | 0% | 6.72 ms | 14.68 ms | < 500 ms ✓ |
| [Write](performance/write-test-results.md): create, update and delete content, Basic Auth | 1,459 | 0% | 121.20 ms | 165.17 ms | < 500 ms ✓ |
| [Geocoding](performance/geocoding-test-results.md): five dataset villages and a same-name village, real Nominatim | 9 | 0% | about 1 s (cached: 0.01 s) | - | - |
| [Village search](performance/village-search-test-results.md): list, search by name, sort and filter, public | 1,344 | 0% | 14.21 ms | 27.76 ms | < 500 ms ✓ |

The geocoding row includes an expected HTTP 404 for a non-settlement result; 0% denotes no unexpected failures.

The Read, Write and Geocoding rows were measured before the optimization below. The original Village search benchmark was measured on 2026-12-01. Updated measurements from 2026-12-05 are available in the Final Integration Improvements section.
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

| Member | Main Contributions |
|---|---|
| Aesha Majid | Project initialization, database design and migrations, governorates and sources APIs, village CRUD, historical names, nearby places, search and pagination, core audit and verification, automated testing, Dockerization, architecture and ERDs, real dataset processing and integration, final integration and performance retesting. |
| Seba Abd-Aljawad | Seven village content modules, shared content foundation, content validation and permissions, content verification and audit logging, automated testing, real data collection, data quality review, security and operational documentation, village search performance testing and release integration. |
| Shahd Nabulsi | Authentication and authorization, user management, verification reviews, data conflicts, audit logging infrastructure, error handling and security configuration. |
| Shereen Hasan | External geocoding integration, geographic governorate matching and resilience, performance testing and profiling, authentication optimization, OpenAPI and Apidog contract testing, ADRs, automated testing, technical documentation and real data collection. |

Detailed individual contributions and Git evidence are documented separately in the Project Progress Report.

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

Before the integration improvements on 2026-12-05, all 299 automated tests passed with zero failures, errors, or skipped tests. Geocoding was also manually tested for all five villages.

### Final Village Search Integration Retest

On 2026-12-05, village search was extended to support historical and
alternative names, and verification status validation was improved.

The final integrated suite passed all 305 automated tests.

See [Final Integration Improvements](#final-integration-improvements---2026-12-05)
for regression testing, Docker verification, database inspection,
live API validation and performance results.

## Final Integration Improvements - 2026-12-05

### Village Search Improvements

- Added verification status validation and normalization.
- Invalid status values now return HTTP 400.
- Supported statuses: PENDING, VERIFIED and REJECTED.
- Status filtering is case-insensitive.
- Blank status values are treated as omitted filters.
- Added historical and alternative village name search.
- Implemented a correlated EXISTS subquery.
- Prevented duplicate village results.
- Preserved filtering, sorting and pagination.
- Updated OpenAPI search documentation.
- No database schema or ERD changes were required.

### Automated Regression Testing

- Initial integrated test suite: 299 passing tests.
- Added six regression tests.
- Updated existing search unit tests.
- Final test suite: 305 passing tests.
- Failures: 0.
- Errors: 0.
- Skipped: 0.
- Execution time: 41.252 seconds.
- Build result: SUCCESS.

### Live API Verification

- Arabic and English name search.
- Partial and case-insensitive search.
- Governorate and verification status filtering.
- Ascending and descending sorting.
- Pagination and combined filters.
- Empty search results.
- Historical name search using real village data.
- Invalid parameters returning HTTP 400.
- Nonexistent villages returning HTTP 404.
- Unified JSON error responses.
- X-Request-ID response headers.

All tested scenarios passed after the final fixes.

### Final Docker and Database Verification

| Metric | Result |
|---|---|
| Docker rebuild | Successful |
| Application startup | 7.907 seconds |
| PostgreSQL | Healthy |
| Flyway migrations | 17 validated |
| Schema version | V30 |
| Application tables | 16 |
| Flyway metadata tables | 1 |
| Foreign key constraints | 31 |
| Database indexes | 36 including Flyway |
| JPA repositories | 16 |
| Existing dataset | Preserved |

### Real Dataset Verification (Existing Development Database)

| Data category | Records |
|---|---:|
| Governorates | 1 |
| Villages | 5 |
| Village names | 2 |
| Nearby places | 28 |
| Population records | 28 |
| Village history | 5 |
| Historical events | 50 |
| Landmarks | 33 |
| Cultural heritage | 11 |
| Economic activities | 21 |
| Public facilities | 33 |
| Sources | 54 |

All five villages were accessible through the REST API.

The coordinate seed logic was reviewed. It matches villages by name
and governorate and preserves existing coordinates.

The existing database volume was preserved during the Docker rebuild.
Dataset availability does not establish independent data accuracy.

### Final Search Performance Evidence

Both retests used k6 v2.4.0 through Docker, up to five virtual users,
two minutes of load and the existing five-village dataset.

| Metric | Original | Retest | Historical |
|---|---:|---:|---:|
| Requests | 1344 | 1365 | 462 |
| Average (ms) | 14.21 | 9.87 | 11.07 |
| Median (ms) | 12.35 | 8.64 | 11.61 |
| p95 (ms) | 27.76 | 17.71 | 15.03 |
| Maximum (ms) | 75.87 | 34.85 | 28.13 |
| Throughput (req/s) | 11.17 | 11.29 | 3.84 |
| Error rate | 0% | 0% | 0% |
| Successful checks | 100% | 100% | 100% |

- Search retest: 2275 successful checks.
- Historical search: 1848 successful checks.
- Correct village identity verified.
- No duplicate results observed.
- All configured performance thresholds passed.

Evidence:

- [Original results](performance/results/village-search.json)
- [Search retest](performance/results/village-search-after-integration.json)
- [Historical search results](performance/results/village-historical-search.json)
- [Historical search script](performance/village-historical-search-test.js)
- [Complete integration report](performance/final-search-integration-results.md)

The observed latency reduction cannot be attributed solely to the
search changes because benchmark environments may differ.

Historical search sends one request per iteration, while the original
scenario sends three. Their throughput is not directly comparable.

Larger datasets and higher concurrency are required to assess scalability.
