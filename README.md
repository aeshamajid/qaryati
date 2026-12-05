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
- [Core Audit and Verification](#core-audit-and-verification)
- [Documentation](#documentation)
- [Architecture Decision Records](#architecture-decision-records)
- [Geocoding Integration](#geocoding-integration)
- [Performance Results](#performance-results)
- [Security Note](#security-note)
- [Team](#team)
- [Aesha - Detailed Individual Contributions](#aesha---detailed-individual-contributions)
- [Seba - Detailed Individual Contributions](#seba---detailed-individual-contributions)
- [Shereen - Detailed Individual Contributions](#shereen---detailed-individual-contributions)
- [Shahd - Detailed Individual Contributions](#shahd---detailed-individual-contributions)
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
- All 299 automated tests passed on the integrated develop branch before the final integration improvements.
- Zero test failures, errors, or skipped tests.
- Before the final integration improvements, a fresh-clone test on develop verified an empty database, 17 migrations, initial administrator, real dataset seed, public and authenticated requests, X-Request-ID, and all 299 tests.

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

| Member | Area |
|---|---|
| Aesha | Project foundation, database design and migrations, core reference-data APIs, village management, historical names, nearby places, search and pagination, automated testing, Dockerization, architecture and ERDs, core audit and verification, real dataset integration, final integration and performance retesting. [Full individual contributions and Git evidence](#aesha---detailed-individual-contributions) |
| Seba | Village content modules, content verification and audit, real village data and source collection, data quality review and final integration testing |
| Shahd | Security, authentication, user management, verification reviews, data conflicts, audit logging, request ID correlation and error handling. [Full individual contributions and Git evidence](#shahd---detailed-individual-contributions) |
| Shereen | Geocoding integration and governorate matching, performance testing, bottleneck analysis and authentication optimization, OpenAPI specification and API testing with Apidog, ADRs, real village data and source collection. [Full individual contributions and Git evidence](#shereen---detailed-individual-contributions) |
## Aesha - Detailed Individual Contributions

### 1. Project Initialization and Configuration

- Created and initialized the GitHub repository.
- Established the initial Spring Boot backend project.
- Configured Java, Maven, Maven Wrapper and project dependencies.
- Configured application.properties and database connectivity.
- Configured .gitignore and .gitattributes.
- Established the initial Spring Security configuration.
- Configured the initial PostgreSQL Docker Compose environment.
- Created the initial application startup test.
- Integrated the existing local backend with the GitHub repository.
- Established the initial project structure for subsequent team development.

Git evidence: 4abe4be, 10ae24b, 8749607.

### 2. Database Design and Implementation

- Designed the initial relational database schema.
- Defined database relationships, primary keys and foreign keys.
- Established the initial database structure for all project modules.
- Configured Flyway database migration management.
- Implemented all 16 initial database migrations, V1 through V16.
- Prepared the initial database ERD.
- Prepared and corrected the final database ERD to reflect the integrated schema.

The initial migrations established the following tables:

| Migration | Table |
|---|---|
| V1 | governorates |
| V2 | sources |
| V3 | villages |
| V4 | village_names |
| V5 | population_records |
| V6 | historical_events |
| V7 | landmarks |
| V8 | economic_activities |
| V9 | facilities |
| V10 | cultural_heritage |
| V11 | nearby_places |
| V12 | users |
| V13 | village_history |
| V14 | verification_reviews |
| V15 | audit_logs |
| V16 | data_conflicts |

The initial database foundation supported the subsequent implementation
of the individual business modules by all team members.

Git evidence: 10ae24b, e87609c, fec4bf1, 02038c8.

### 3. Governorates Management Module

- Implemented Governorate entity.
- Implemented GovernorateRepository.
- Implemented GovernorateService.
- Implemented GovernorateController.
- Implemented GovernorateResponse DTO.
- Implemented governorate reference-data retrieval APIs.
- Integrated governorates with the relational database.

Git evidence: 10ae24b.

### 4. Sources Management Module

- Implemented Source entity.
- Implemented SourceRepository.
- Implemented SourceService.
- Implemented SourceController.
- Implemented SourceResponse DTO.
- Implemented source reference-data retrieval APIs.
- Established the source-reference foundation for documented village data.

Git evidence: 10ae24b.

### 5. Village Management Module

- Implemented Village entity and database mapping.
- Implemented VillageRepository.
- Implemented VillageService.
- Implemented VillageController.
- Implemented VillageRequest and VillageResponse DTOs.
- Implemented village creation.
- Implemented village listing and retrieval by ID.
- Implemented village updates.
- Implemented village deletion.
- Implemented request and business-rule validation.
- Validated required Arabic village names.
- Integrated village records with governorates and sources.
- Implemented paired-coordinate validation.
- Handled missing villages and invalid references.
- Implemented service-level transaction boundaries.

Git evidence: 3032b2e, 1b632f2, 06cd61a, 625b083, 6d6dcc0.

### 6. Historical and Alternative Village Names Module

- Implemented VillageName entity and database mapping.
- Implemented VillageNameRepository.
- Implemented VillageNameService.
- Implemented VillageNameController.
- Implemented request and response DTOs.
- Implemented historical and alternative name creation.
- Implemented retrieval of names associated with a village.
- Integrated name records with village and source references.
- Implemented request and business-rule validation.
- Implemented unit and integration tests.

Git evidence: 1b632f2, e450170, 2dfa047.

### 7. Nearby Places Module

- Implemented NearbyPlace entity and database mapping.
- Implemented NearbyPlaceRepository.
- Implemented NearbyPlaceService.
- Implemented NearbyPlaceController.
- Implemented request and response DTOs.
- Implemented nearby-place creation and retrieval.
- Integrated nearby places with their associated villages.
- Implemented request and business-rule validation.
- Implemented unit and integration tests.

Git evidence: 1b632f2, ce37097, bd6ee80.

### 8. Search, Filtering, Sorting and Pagination

- Implemented village search by Arabic and English names.
- Implemented case-insensitive partial name matching.
- Implemented filtering by governorate.
- Implemented filtering by verification status.
- Implemented dynamic queries using JPA Specifications.
- Extended VillageRepository with specification-based queries.
- Implemented configurable sorting.
- Implemented ascending and descending sort directions.
- Implemented pagination and page metadata.
- Implemented pagination parameter validation.
- Enforced a maximum page size of 100.
- Stabilized pagination JSON serialization.
- Resolved the PageImpl serialization issue.
- Unified the village pagination response structure.
- Updated the corresponding OpenAPI response documentation.
- Implemented search, filtering and pagination tests.

Git evidence: 17ecadd, 9108766, bd9d8f6.

### 9. Automated Testing and Test Environment

- Implemented the initial application startup test.
- Implemented VillageService unit tests.
- Implemented village CRUD and validation tests.
- Implemented village search and filtering tests.
- Implemented VillageNameService unit tests.
- Implemented NearbyPlaceService unit tests.
- Implemented PostgreSQL-backed village integration tests.
- Expanded VillageControllerIntegrationTest.
- Implemented VillageNameControllerIntegrationTest.
- Implemented NearbyPlaceControllerIntegrationTest.
- Implemented village deletion integration tests.
- Implemented required Arabic name validation tests.
- Updated pagination serialization assertions.
- Implemented CoreAuditIntegrationTest.
- Updated existing service tests to verify audit behavior.
- Configured application-test.properties.
- Established a separate PostgreSQL test environment.
- Updated Maven test configuration.
- Documented the project testing strategy.
- Executed integrated regression testing.

Git evidence: 10ae24b, 17ecadd, 625b083, e450170, ce37097,
9644de8, bd9d8f6, 2dfa047, bd6ee80, 0ba0c67, 6d6dcc0,
9108766, bb0802d, e6a0596.

### 10. Dockerization and Environment Configuration

- Established the initial Docker Compose database configuration.
- Created the backend Dockerfile.
- Created .dockerignore.
- Created .env.example.
- Configured environment-based application and database settings.
- Extended Docker Compose to run the backend and PostgreSQL.
- Configured communication between application and database containers.
- Configured persistent database storage.
- Documented Docker prerequisites and startup instructions.
- Documented environment configuration.
- Documented local development and testing instructions.
- Verified Docker rebuilds and application startup.

Git evidence: 10ae24b, 103e379, e6a0596.

### 11. Core Audit Logging and Verification Improvements

- Integrated the shared ContentAuditor into the core services.
- Added audit logging for village creation.
- Added audit logging for village updates.
- Added audit logging for village deletion.
- Added audit logging for village-name creation.
- Added audit logging for nearby-place creation.
- Recorded previous and updated village data snapshots.
- Preserved actor identification and operation timestamps.
- Integrated audit operations with service-level transactions.
- Reset village verification status to PENDING after updates.
- Updated VillageServiceTest.
- Updated VillageNameServiceTest.
- Updated NearbyPlaceServiceTest.
- Created CoreAuditIntegrationTest.
- Verified audit behavior through PostgreSQL integration tests.
- Updated audit coverage and verification documentation.

Git evidence: bb0802d, 0359408.

### 12. Software Architecture and Technical Documentation

- Prepared the software architecture document.
- Documented architectural diagrams and module boundaries.
- Documented technology choices and engineering trade-offs.
- Documented architectural alternatives.
- Documented database design and relationships.
- Documented service responsibilities and architectural layers.
- Prepared the initial database ERD.
- Prepared the final database ERD.
- Corrected the final database ERD.
- Documented testing strategy and environment configuration.
- Updated core audit and verification documentation.
- Updated README setup and execution instructions.
- Documented integrated test results.
- Updated API documentation for pagination and search behavior.

Git evidence: e87609c, fec4bf1, 0359408, e6a0596,
02038c8, 103e379, 9108766.

### 13. Real Dataset Processing and Integration

- Consolidated the village data collected by Seba and Shereen.
- Structured and processed the collected data for database integration.
- Organized village information and source references.
- Prepared scripts/seed-real-data.sql.
- Integrated the real dataset for five Palestinian villages.
- Integrated village identity and historical name information.
- Integrated population and historical records.
- Integrated landmarks, cultural heritage and economic information.
- Integrated public facilities and nearby places.
- Linked imported records with documented sources.
- Extracted village coordinates using Nominatim.
- Integrated coordinates into the database.
- Improved the initial Nominatim result filtering.
- Documented coordinate provenance and geocoding limitations.
- Documented dataset loading instructions.
- Cleaned experimental data from the local development database.
- Preserved pending verification status for imported candidate records.

Git evidence: e270793, 38b0014.

Local database cleanup was an operational development task rather
than a separately committed source-code change.

### 14. Git Workflow and Team Integration

- Initialized the repository and integrated the local backend.
- Worked through dedicated feature, fix and documentation branches.
- Submitted pull requests for implemented features and documentation.
- Integrated team changes into the development workflow.
- Updated local branches from the remote repository.
- Handled branch integration and merge conflicts.
- Reviewed the integrated application.
- Compared main with origin/develop during the final integration review.

Selected pull requests: #1, #15, #16, #18, #19, #20, #21, #22, #23.

### 15. Final Integration and Regression Improvements

Date: 2026-12-05.

- Pulled the latest integrated main branch.
- Verified that main contained all origin/develop commits at the time.
- Inspected the PostgreSQL database schema.
- Verified 17 Flyway migrations and schema version V30.
- Verified 16 application tables.
- Inspected 31 foreign key constraints and 36 database indexes.
- Verified the availability of five villages and 54 sources.
- Reviewed the real dataset and coordinate seed logic.
- Executed the initial integrated suite of 299 tests.
- Identified missing validation for unsupported verification statuses.
- Implemented verification status validation and normalization.
- Returned HTTP 400 for invalid verification status values.
- Supported case-insensitive verification status filtering.
- Treated blank status values as omitted filters.
- Extended search to historical and alternative village names.
- Implemented a correlated EXISTS subquery.
- Prevented duplicate village search results.
- Preserved filtering, sorting and pagination behavior.
- Updated existing search unit tests.
- Added six regression tests.
- Executed the final suite of 305 passing tests.
- Rebuilt and verified the Docker application.
- Preserved the existing database and real dataset.
- Verified public API behavior using real village data.
- Verified unified error responses and X-Request-ID headers.
- Updated OpenAPI search and status parameter documentation.
- Repeated the original k6 village search benchmark.
- Implemented a separate historical-name performance test.
- Verified historical-name search correctness under load.
- Preserved the original benchmark results.
- Exported the new benchmark results as JSON evidence.
- Prepared the final search integration performance report.
- Updated README and individual contribution documentation.

Final automated regression results:

| Metric | Result |
|---|---:|
| Tests executed | 305 |
| Tests passed | 305 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Execution time | 41.252 seconds |

Final search performance results:

| Scenario | Requests | Avg | p95 | Errors |
|---|---:|---:|---:|---:|
| Village search retest | 1365 | 9.87 ms | 17.71 ms | 0% |
| Historical name search | 462 | 11.07 ms | 15.03 ms | 0% |

The historical search scenario passed all 1848 correctness checks.
The general search retest passed all 2275 checks.

All configured performance thresholds passed.

Evidence:
[Final Search Integration Results](performance/final-search-integration-results.md).

### 16. Selected Git Contribution Evidence

| Commit | Files Changed | Insertions | Scope |
|---|---:|---:|---|
| 10ae24b | 37 | 1465 | Backend setup, initial database migrations and core APIs |
| 3032b2e | 5 | 301 | Village read APIs |
| 1b632f2 | 16 | 781 | Village names, nearby places and village management |
| 17ecadd | 5 | 438 | Search, filtering, pagination and tests |
| 625b083 | 1 | 326 | Village CRUD and validation tests |
| e450170 | 1 | 167 | Village name unit tests |
| ce37097 | 1 | 319 | Nearby place unit tests |
| 9644de8 | 3 | 47 | PostgreSQL integration testing |
| bd9d8f6 | 1 | 136 | Extended village integration tests |
| 2dfa047 | 2 | 241 | Village name integration tests |
| bd6ee80 | 1 | 342 | Nearby place integration tests |
| 06cd61a | 2 | 25 | Village deletion |
| 0ba0c67 | 1 | 64 | Village deletion tests |
| 6d6dcc0 | 1 | 15 | Required Arabic name validation |
| 103e379 | 5 | 240 | Dockerization and setup documentation |
| 9108766 | 3 | 21 | Pagination serialization fix |
| fec4bf1 | 4 | 481 | Architecture documentation and final ERD |
| bb0802d | 7 | 872 | Core audit, verification and tests |
| 0359408 | 3 | 35 | Architecture, audit and testing documentation |
| e270793 | 2 | 635 | Real dataset and coordinate integration |
| 38b0014 | 1 | 7 | Nominatim filtering improvements |
| e6a0596 | 1 | 24 | Testing strategy and environment documentation |

Additional binary-document evidence:
- e87609c: initial database ERD.
- 02038c8: corrected final database ERD.

These statistics describe selected historical commits and do not
include the integration improvements completed on 2026-12-05.
Insertion counts indicate change scope, not code quality or productivity.

## Seba - Detailed Individual Contributions

### 1. Village Content Modules

Designed and implemented the seven village content modules end to end
(entity, repository, service, controller, request and response DTOs):

- Population Records: population history per village with year, count, record type and source.
  Duplicate records are rejected by a database unique constraint, and concurrent duplicate
  inserts are mapped to `409 Conflict`.
- Village History: one historical overview per village, created or updated through a single upsert endpoint.
- Historical Events: a timeline of events with optional years, including BCE years.
- Landmarks: landmarks with a type filter and paired coordinate validation
  (latitude and longitude must be given together).
- Cultural Heritage: crafts, foods and agricultural practices with a type filter.
- Economic Activities: crops, livestock, industry, trade and tourism with a type filter.
- Public Facilities: schools, clinics, sports and community facilities with a type filter.

Git evidence: 0c820dc, 60afe8a, 49280b8, 716e176, f0ea246, 4170c13, cb52e85, 3c5da3e, 20b34cb.

### 2. Shared Content Foundation

- Extracted the shared `VillageContent` base entity used by all seven content modules.
- Introduced the `VerificationStatus` enum and the shared `markPendingReview()` rule.
- Implemented `VillageGuard` to return `404` for content requests on a village that does not exist.
- Added a database unique constraint for population records and `village_id` indexes
  on the content tables.

Git evidence: cbb3255, e7b1141, 5ac267b.

### 3. Content Verification Workflow

- Extended verification reviews to support the content record types
  (population, history, events, landmarks, heritage, economy, facilities).
- Ensured that any update to a content record returns it to `PENDING`,
  so modified information is reviewed again.
- Added integration tests showing that review decisions update the status of content records.

Git evidence: 8a3353f, f1d2bb9.

### 4. Role-Based Permissions for Content

- Restricted create and update operations to `ADMIN` and `EDITOR`, and delete operations to `ADMIN`,
  on all seven content modules.
- Opened public read access to village content endpoints in the security configuration.
- Added security integration tests for public reads and role-based writes.

Git evidence: af80900, 76eb3b6, b98e352, cf5c9c5, 3536262, 37e1d17, ffa083a, bd9b9d4, 00b80a1.

### 5. Content Audit Logging

- Implemented the shared `ContentAuditor` component, which records create, update and delete
  operations with JSON snapshots of the data before and after each change.
- Integrated audit logging into all seven content services.
- Added integration tests that verify audit entries, the acting user and the stored snapshots.
- `ContentAuditor` was later reused for the core village audit logging.

Git evidence: ca7a8be, 7bbf08e, 57e60e2, 1dab371, 6dea258, c7209ed, c5cbf46, cc8b43d, 9757727.

### 6. Automated Testing

- Unit tests for the business rules of every content service, with repositories and the auditor mocked.
- PostgreSQL integration tests for the content modules and their database constraints.
- Web-layer tests for request validation and HTTP status codes.
- Made the test database URL configurable through `QARYATI_TEST_DB_URL`,
  so the suite runs on machines with different database ports.
- Added a local seed script for manually testing the content endpoints.

Git evidence: 235d681, 20eef41, 9ba2bee, 5805ba7, 96f3fb6, 3a94d3c, 045e895, c1f5194, 7f2c828, 539e9e5, 67f42ee.

### 7. Real Village Data Collection

- Collected real data and source references for the dataset villages, including Sebastia, Burqa,
  Asira ash-Shamaliya, Awarta and Jamma'in, together with Shereen.
- Covered population records, history, historical events, landmarks, cultural heritage,
  economic activities and public facilities.
- Used historical and official sources (the 1922 and 1931 censuses, Village Statistics 1945,
  the 1961 Jordanian census, PCBS censuses, the 1596 Ottoman tax register, the Survey of
  Western Palestine, ARIJ village profiles) and Arabic sources (ARIJ Arabic guides,
  An-Najah University research, the Institute for Palestine Studies).
- Recorded conflicting values side by side with their sources instead of choosing one silently.
- Delivered the data as a shared spreadsheet that was used to prepare the SQL seed script.

### 8. Data Quality Review of the Real Dataset

- Loaded the seed script on Docker and compared the record counts of every village
  with the collected data across all seven content modules.
- Verified the content APIs on real data: public reads, `401` without credentials,
  creation as `ADMIN`, validation errors, audit entries and `PENDING` status.
- Documented the missing and conflicting data strategy, the validation rules and the review results.
- Reported follow-ups to the team: missing Awarta shrines in the seed, coordinate updates matched by
  name only, an unnecessary session cookie (later fixed with stateless sessions) and empty request IDs
  in audit logs (later fixed with request ID correlation).

Git evidence: d811557 (`docs/data-quality.md`).

### 9. Security and Operational Decisions

- Checked the documentation against the project specification and found that CORS, token lifetime
  and the reasoning behind rate limiting were not documented.
- Documented each security and operational decision with its reason and the production alternative:
  HTTP Basic and stateless sessions, token lifetime, CSRF, CORS, rate limiting, HTTPS,
  configuration environments, secret management and request tracing.

Git evidence: 030f32f (`docs/security-decisions.md`).

### 10. Village Search Performance Test

- Added the read-heavy k6 scenario required by the specification: village listing,
  search by name with sorting, and filtering by verification status.
- Result on the integrated code (5 virtual users, 2 minutes): 1,344 requests,
  average 14.21 ms, p95 27.76 ms, 0% errors, all 2,240 checks passed.

Git evidence: e716072.

### 11. Final Integration Testing and Release

- Ran the final integration test on a fresh clone of `develop` with an empty database:
  Docker startup, 17 Flyway migrations, initial administrator creation, real dataset seed,
  public and authenticated requests, `X-Request-ID`, and all 299 automated tests passing.
- Updated the README with the final test count, the new documentation links and the integration results.
- Opened and merged the release pull request from `develop` into `main` (#30).

Git evidence: 47c4efa.

### 12. Git Workflow and Team Integration

- Worked on feature branches (`feature/saba-content`, `fix/seba-final-content-review`,
  `docs/seba-final-readme`, `docs/seba-security-decisions`, `perf/seba-village-search-test`)
  and merged through pull requests into `develop`.
- Kept commits small and focused, one module or concern per commit, with conventional messages.
- Reviewed and merged teammates' pull requests, including #1, #3, #5, #8, #9, #13, #14, #15, #16 and #17,
  always with merge commits so every member's commits stay traceable.

### 13. Selected Git Contribution Evidence

| Commit | Files Changed | Insertions | Scope |
|---|---:|---:|---|
| 0c820dc | 7 | 324 | Population records API with validation |
| cbb3255 | 3 | 101 | Shared VillageContent base entity, VerificationStatus and VillageGuard |
| 49280b8 | 6 | 224 | Village historical overview API |
| 716e176 | 6 | 270 | Historical events timeline API |
| f0ea246 | 7 | 322 | Landmarks API with coordinate validation |
| 4170c13 | 7 | 266 | Cultural heritage API |
| cb52e85 | 7 | 266 | Economic activities API |
| 3c5da3e | 7 | 269 | Public facilities API |
| c1f5194 | 1 | 280 | PostgreSQL integration tests for content modules |
| 7f2c828 | 1 | 293 | Web-layer validation and status code tests |
| 8a3353f | 2 | 53 | Verification support for content record types |
| f1d2bb9 | 1 | 184 | Content verification integration tests |
| 00b80a1 | 1 | 161 | Content security integration tests |
| ca7a8be | 1 | 42 | ContentAuditor |
| 9757727 | 1 | 161 | Content audit integration tests |
| bf97bf3 | 1 | 150 | Content modules documentation |
| d811557 | 1 | 114 | Data quality strategy and real dataset review |
| 030f32f | 2 | 104 | Security and operational decisions |
| e716072 | 4 | 279 | k6 village search test and results |

In total, 48 non-merge commits on `develop` (as of 2026-12-05), in addition to merge commits
for reviewed pull requests. Insertion counts indicate change scope, not code quality or productivity.

### 14. Note on Git Identities

My commits appear under two Git identities because of a typo in my local Git email configuration.
Both identities belong to me (GitHub account `SebaAbdAljawwad`):

| Identity in the history | Email | Commits |
|---|---|---|
| Seba Abd-Aljawad | `12217424@stu.najah.edu` (missing the leading "s") | Commits made from my machine until 2026-11-30 |
| SebaAbdAljawwad | `s12217424@stu.najah.edu` (my GitHub email) | Pull requests merged on GitHub, and all commits after the email was corrected on 2026-11-30 |

Because the first email is not linked to my GitHub account, those commits show my name but not my
GitHub profile, and the GitHub contributors graph counts fewer of them. The history was not rewritten,
because rewriting shared commits would break every teammate's copy of the repository.
All of my commits from both identities can be listed with:

```bash
git log origin/develop --author="12217424@stu.najah.edu" --oneline
```

## Shereen - Detailed Individual Contributions

### 1. External Geocoding Integration

- Designed the integration behind a `GeocodingProvider` interface, so the external provider can be
  replaced without changing the service or the controller.
- Implemented `NominatimGeocodingProvider` (OpenStreetMap) and the
  `GET /api/v1/geocoding?villageName=...&governorateName=...` endpoint.
- Added the resilience mechanisms:
  - connection timeout (2 s) and read timeout (3 s);
  - one retry on temporary failures (`@Retryable`);
  - caching of results (`@Cacheable`);
  - a rate limiter that allows at most one request per second, following the Nominatim usage policy.
- Restricted geocoding to `ADMIN` and `EDITOR`, which protects the shared Nominatim quota from
  anonymous use, and added security integration tests for the access rules and the error format.

Git evidence: c36e0f0, e56766b.

### 2. Geocoding Review: Same-Name Villages and Governorate Matching

- Found that the governorate parameter was used only in the cache key. As a result,
  `برقة / رام الله والبيرة` returned the coordinates of Burqa in Nablus.
- Found that Nominatim does not return the governorate in the address of Palestinian villages (only
  the Oslo area and "West Bank"), so text matching was not possible.
- Implemented geographic matching:
  - the governorate boundary is looked up once and kept in memory;
  - the village is searched only inside the governorate's bounding box;
  - a result is accepted only if its point lies inside the governorate polygon (`GovernorateArea`).
- Replaced the unbounded `simple` cache with Caffeine (1,000 entries, 24-hour expiry), and stopped
  caching "not found" results.
- Extended the retry to `5xx` responses, kept `429 Too Many Requests` non-retried, and mapped
  provider failures to `503 Service Unavailable` in the shared error format.
- Verified against the real Nominatim service: each governorate now returns its own Burqa, and
  عصيرة الشمالية correctly returns `404`, because OpenStreetMap maps only a road with that name.

Git evidence: a6b6960, 9822862 (`performance/geocoding-test-results.md`, ADR-002 update).

### 3. Performance Testing with k6

- Read test for the public reference-data endpoints.
- Authenticated write test with a full create, update and delete cycle. Its `setup()` and
  `teardown()` create and remove a dedicated test village, so existing data is never changed.
- Authentication overhead test (`auth-overhead-test.js`), which calls the same endpoint with and
  without HTTP Basic to isolate the cost of authentication.
- Defined thresholds for the error rate, p95 and checks, and documented average, median, p90, p95,
  maximum, throughput and error rate for every test.

Git evidence: c36e0f0, 57317c3, a6b6960.

### 4. Bottleneck Analysis and Performance Optimization

- **Bottleneck:** the same endpoint averaged 2.22 ms anonymously and 138.11 ms with HTTP Basic.
- **Root cause, proven with Java Flight Recorder:** 98–100% of the request-thread CPU samples in the
  authenticated phase were inside `BCrypt.key`, because HTTP Basic re-checks the password hash on
  every request.
- **Optimization:** implemented `CachingDaoAuthenticationProvider`, which remembers a successful
  password check for 5 minutes without weakening security:
  - the user is still loaded from the database on every request, so disabling an account or changing
    a role takes effect immediately;
  - a password change invalidates the cached check;
  - failed checks are never cached, so brute force stays slow;
  - only an HMAC-SHA256 of the password is kept in memory, with a random per-process key;
  - the cache is bounded to 1,000 entries.
- Documented the decision and the rejected alternatives (lower BCrypt cost, sessions or tokens,
  `UserCache`) in ADR-004.

Git evidence: a6b6960, 9822862 (`performance/optimization-results.md`, ADR-004).

### 5. Final Before and After Measurements

- Repeated the measurements after the Content Modules review (#25) and the Security & Logging
  changes (#26) were merged, because the request ID filter and stateless sessions run on every
  request.
- Used identical conditions for both runs: same machine, same database and real dataset, same
  scripts, a fresh Docker build for each run and a warm-up before each measurement.

| Test | Metric | Before | After |
|---|---|---:|---:|
| Authentication overhead (10 VUs, 30 s) | Avg / p95 | 148.14 / 200.37 ms | 4.84 / 9.93 ms |
| | Throughput | 68 requests/s | 1,999 requests/s |
| Write workload (5 VUs, 2 min) | Avg / p95 | 84.78 / 93.63 ms | 8.60 / 13.43 ms |
| | Error rate | 0% | 0% |

- Discarded and documented one run that was affected by a temporary Docker connection reset, and
  repeated it on the same build with a clean result.
- Stored the raw k6 summaries of every run in `performance/results/`.

Git evidence: a98921d.

### 6. Compatibility of the Optimization with the Security Changes

- After the stateless security and request ID changes were merged, added integration tests that run
  through the real security chain with users stored in the test database. They verify that:
  - three stateless requests trigger only one BCrypt check;
  - no session or cookie is created, and every response carries its own `X-Request-ID`;
  - a wrong password, a deactivated account, a role change and a password change are applied
    immediately after a cached login.

Git evidence: a91e011.

### 7. OpenAPI Specification and API Testing with Apidog

- Wrote the OpenAPI 3 specification covering all 66 API operations, with request and response
  schemas, the shared error format and HTTP Basic security, and imported it into Apidog.
- Fixed the validation warnings in Apidog: optional fields were marked as `nullable`, and response
  schemas were flattened from `allOf` into explicit properties.
- Built an automated contract check that calls every documented operation against the running
  application and validates each status code and response body against the schema: 66 of 66
  operations covered, 0 schema mismatches.
- Added the missing documented responses that the check found: `409` for deleting a village that
  still has related data, `503` for geocoding provider failures, and `403` for the new village role
  rules. Verified the role rules with temporary `EDITOR` and `REVIEWER` accounts.
- Re-imported the final specification into Apidog and validated the requests there, including
  geocoding with Basic Auth. Credentials are kept only as local environment values.
- Reported to the Security owner that any authenticated user could delete a village. This was fixed
  in #26.

Git evidence: 393e1d0, 15fe3ea, b0c99bb, 7d9f3c1, 8ba1f84 (`docs/api/api-test-results.md`).

### 8. Architecture Decision Records

| ADR | Decision |
|---|---|
| ADR-001 | Geocoding provider abstraction with Nominatim as the first provider |
| ADR-002 | Timeouts, retry, caching, rate limiting and geographic governorate matching |
| ADR-003 | k6 for load and performance testing |
| ADR-004 | Caching successful BCrypt password checks for HTTP Basic |

Git evidence: c36e0f0, 9822862.

### 9. Project Documentation

- Wrote the initial README sections for setup, running the tests, the API overview, documentation
  links, ADRs and performance results.
- Wrote the performance, geocoding and API test result documents, and updated the geocoding cache
  description in the architecture document.
- Removed debug `TRACE` logging and raw k6 output files from the repository.

Git evidence: d9a177d, 0a0cbfc, 5f1bd68, 07594ed.

### 10. Real Village Data Collection

- Collected real data for the five dataset villages together with Seba: Asira ash-Shamaliya,
  Sebastia, Awarta, Burqa and Jamma'in.
- Covered location and area, Oslo area classification, local authority, population history,
  historical periods and events, landmarks, cultural heritage, economic activities, public
  facilities and neighbouring villages.
- Used readable and checkable references: ARIJ village profiles, PCBS census results, the 1922 and
  1931 censuses, Village Statistics 1945, the 1961 Jordanian census, the Survey of Western
  Palestine, UNESCO and Wikipedia articles with their cited sources.
- Organized the data in a shared spreadsheet with one sheet per database table and a separate
  sources sheet, where every value refers to a source key with a clickable link.

### 11. Automated Testing

41 automated tests in 8 test classes:

| Test class | Tests | Scope |
|---|---:|---|
| `CachingDaoAuthenticationProviderTest` | 8 | Password check caching and every security rule of the cache |
| `CachingAuthenticationIntegrationTest` | 6 | The cache with stateless security, request IDs and real users |
| `GeocodingSecurityIntegrationTest` | 7 | Geocoding roles, validation, 404 and 503 responses |
| `NominatimGeocodingProviderTest` | 7 | Same-name villages, non-settlement results, unknown governorates |
| `NominatimResilienceTest` | 6 | Cache, retry on timeout and 5xx, no retry on 429, read timeout |
| `GovernorateAreaTest` | 5 | Point-in-polygon checks, holes, MultiPolygon and bounding-box fallback |
| `NominatimRateLimiterTest` | 1 | One request per second |
| `RetryTest` | 1 | Retry after a connection failure |

External calls are replaced by fake Nominatim responses, so the tests never depend on the internet.

### 12. Git Workflow and Team Integration

- Worked on feature branches (`feature/shereen-integration`, `fix/shereen-openapi-nullable`,
  `feature/shereen-final-performance`, `docs/shereen-readme-contributions`) and merged through pull
  requests into `develop` (#14, #17, #24).
- Merged the latest `develop` into the feature branch before each review and ran the full test suite
  on the integrated code: 299 tests passing, with no conflicts.
- Coordinated the shared files with their owners: `SecurityConfig` with Shahd, and the README test
  count with Aesha.

### 13. Selected Git Contribution Evidence

| Commit | Files Changed | Insertions | Scope |
|---|---:|---:|---|
| c36e0f0 | 19 | 631* | Geocoding integration, resilience, read test and ADR-001 to ADR-003 |
| e56766b | 3 | 99 | Geocoding access rules and security integration tests |
| 57317c3 | 4 | 247 | Authenticated k6 write test and results |
| 393e1d0 | 1 | 1,244 | OpenAPI specification for all 66 operations |
| d9a177d | 1 | 163 | README setup, testing, API overview and performance sections |
| b0c99bb | 1 | 144 | OpenAPI schemas without `allOf` for Apidog |
| a6b6960 | 14 | 1,197 | Password check caching, governorate matching and tests |
| 9822862 | 10 | 1,016 | Optimization analysis, ADR-004 and geocoding documentation |
| a98921d | 9 | 796 | Final before and after measurements |
| a91e011 | 1 | 141 | Integration tests for the cache with stateless security |

\* Git reports 11,975 insertions for c36e0f0. 11,344 of them were a raw k6 output file that was
later removed from the repository (07594ed), so they are not counted here.

In total, 16 non-merge commits on `develop` (as of 2026-12-05), in addition to merge commits for
integrating `develop` into the feature branches. Insertion counts indicate change scope, not code
quality or productivity.

## Shahd - Detailed Individual Contributions

**Role:** Authentication, Verification, Audit, and Security

I was responsible for implementing the security and verification-related features in the Qaryati project. My work included authentication, user management, role-based access control, verification reviews, data conflict management, audit logging, standardized error responses, request ID tracking, testing, and documentation.

### 1. Authentication and Security Configuration

I implemented the authentication and security configuration for the application.

My contributions included:

- Configuring Spring Security to protect the application's API endpoints.
- Implementing HTTP Basic Authentication.
- Connecting authentication with the custom user details service.
- Configuring BCrypt password encoding to securely store user passwords.
- Setting up the authentication provider using `DaoAuthenticationProvider`.
- Enabling method-level security using `@EnableMethodSecurity`.
- Applying role-based access control to restrict operations according to user roles.
- Configuring stateless session management so the application does not depend on server-side sessions.
- Applying security permissions to village-related operations.

### 2. User Management

I implemented the user management functionality to allow administrators to manage system users.

My contributions included:

- Creating user management endpoints.
- Allowing administrators to create and view users.
- Implementing operations to retrieve and update user information.
- Adding the ability to activate and deactivate user accounts.
- Adding the ability to change user roles.
- Restricting user management operations to users with the ADMIN role.
- Applying password encoding when handling user passwords.

The system supports three main roles:

- **ADMIN:** Manages users and has administrative permissions.
- **EDITOR:** Can perform permitted content management operations.
- **REVIEWER:** Handles permitted verification and review operations.

### 3. Verification Reviews

I implemented the verification review functionality to allow authorized users to review village information and decide whether submitted records should be accepted or rejected.

My contributions included:

- Implementing the verification review API.
- Creating verification review records containing the village, record type, record ID, reviewer, decision, review note, and review date.
- Allowing authorized ADMIN and REVIEWER users to submit verification decisions.
- Supporting the verification decisions: PENDING, VERIFIED, and REJECTED.
- Updating the verification status of the related record according to the review decision.
- Recording who reviewed the record and when the review took place.
- Applying authorization rules to protect verification operations.

### 4. Data Conflict Management

I implemented the data conflict functionality to help manage situations where different sources provide conflicting information about the same village data.

My contributions included:

- Implementing the data conflict API.
- Allowing authorized users to report conflicts between data sources.
- Storing the conflicting information for review.
- Implementing conflict resolution functionality.
- Recording the resolution decision and its explanation.
- Applying role-based permissions to conflict reporting and resolution operations.
- Testing conflict creation and resolution using different user roles and data sources.

### 5. Audit Logging

I implemented the audit logging functionality to keep track of important actions performed in the system.

My contributions included:

- Implementing the audit log functionality.
- Recording the user who performed an action.
- Recording the affected entity type and entity ID.
- Recording the action performed.
- Storing old and new values when applicable.
- Recording the date and time of the action.
- Restricting access to audit log records according to the security rules.
- Integrating request ID information with audit logs to help trace requests.

### 6. Request ID Correlation

I implemented request ID correlation to make it easier to trace requests across the application and connect them with their related audit log records.

My contributions included:

- Implementing a request ID filter.
- Reading the `X-Request-ID` header when it is provided by the client.
- Generating a UUID when the request does not contain an ID.
- Adding the request ID to the HTTP response header.
- Storing the request ID in the logging context using MDC.
- Connecting the request ID with audit log records.
- Cleaning up the logging context after processing each request.

### 7. Unified Error Handling and Authentication Errors

I worked on improving how the application handles errors by providing a consistent JSON response format.

My contributions included:

- Creating a structured `ErrorResponse` model.
- Implementing a global exception handler for API errors.
- Returning consistent JSON responses for different exception types.
- Handling authentication failures using a custom JSON authentication entry point.
- Returning the structured error format for unauthenticated requests (401).
- Keeping authorization errors and other API errors consistent with the application's error response structure.
- Adding tests to verify that the expected error responses are returned.

### 8. Testing

I implemented and updated automated tests to verify the security-related features and their expected behavior.

My testing contributions included:

- Writing tests for user management operations.
- Writing tests for verification review operations.
- Writing tests for data conflict creation and resolution.
- Writing tests for audit log functionality.
- Testing authentication and authorization behavior.
- Testing that unauthenticated requests return the correct structured 401 response.
- Testing the unified error response format.
- Preparing test data by creating the required users, villages, and data sources before running tests.
- Improving test setup to make tests more independent and reliable.

### 9. Documentation

I contributed to documenting the security and verification features in the project README.

My documentation contributions included:

- Explaining the authentication process.
- Documenting the available user roles and their permissions.
- Explaining how the initial administrator account is created.
- Documenting verification reviews and their possible decisions.
- Explaining data conflict management.
- Documenting audit logging and request ID correlation.
- Updating the security and audit documentation to reflect the implemented functionality.

### 10. Selected Git Contribution Evidence

The following commits show some of my main contributions throughout the project:

| Commit | Contribution |
|---|---|
| `da08c0a` | Implement security, verification, conflict and audit modules |
| `11ca4d0` | Add security tests for audit, conflicts and verification |
| `a244f33` | Seed village, sources and users for data conflict tests |
| `4a2a613` | Seed a user before each user controller test |
| `30ec719` | Seed a village and users before each verification test |
| `5776852` | Add structured ErrorResponse model |
| `6b5a48d` | Add a consistent JSON error format for API errors |
| `7c5564a` | Add JSON authentication entry point for 401 responses |
| `8f48ae3` | Move JsonAuthenticationEntryPoint to the config package |
| `cf22c0c` | Return structured error responses for unauthenticated requests |
| `96f8978` | Test structured 401 authentication responses |
| `709dcca` | Document authentication, roles, verification, conflicts and audit |
| `c2d6a25` | Document how the initial administrator is created |
| `5640b98` | Add request ID correlation to audit logs |
| `f13c7e2` | Enforce stateless security and village role permissions |
| `2b9d3ee` | Update security and audit documentation |

Through these contributions, I worked on securing the application, controlling access to its features, supporting data verification and conflict resolution, and improving the traceability and reliability of the system.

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

### Git and Integration Review

- Pulled the latest integrated main branch.
- Confirmed that main contained all origin/develop commits.
- Created the fix/aesha-final-integration branch.
- Preserved previous team contributions and documentation.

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

### Real Dataset Verification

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
