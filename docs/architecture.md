# Qaryati – Software Architecture and Engineering Decisions

## 1. Architecture Overview

Qaryati is an API-centric backend application designed to provide structured, reliable, and source-based information about Palestinian villages.

The system follows a **Layered Modular Monolith Architecture with Package-by-Feature Organization**.

The application is deployed as a single Spring Boot service connected to a PostgreSQL database. Its functionality is organized into feature-oriented packages, with separate responsibilities for API handling, business logic, persistence, security, and external integrations.

This architecture was selected to balance maintainability, modularity, testability, development efficiency, and deployment simplicity.

## 2. High-Level Architecture Diagram

```mermaid
flowchart TD
    Client["API Clients / Apidog"]

    subgraph Application["Qaryati - Spring Boot Application"]
        Security["Spring Security"]
        Controllers["REST Controllers / API v1"]
        DTOs["Request and Response DTOs"]
        Services["Business Services"]
        Persistence["JPA Repositories / JdbcTemplate"]
        Shared["Shared Content Components"]
        Audit["Audit Service"]
        Exceptions["Global Exception Handling"]
        Geocoding["Geocoding Service"]
        Provider["GeocodingProvider Interface"]
        Nominatim["Nominatim Provider"]
        Resilience["Caching / Retry / Rate Limiting"]

        Security --> Controllers
        Controllers --> Services
        Controllers --- DTOs
        Controllers -.-> Exceptions
        Services --> Persistence
        Services --> Shared
        Shared --> Audit
        Services --> Audit
        Audit --> Persistence
        Controllers --> Geocoding
        Geocoding --> Provider
        Nominatim -.->|implements| Provider
        Geocoding --- Resilience
        Nominatim --- Resilience
    end

    Database[("PostgreSQL 17")]
    External["External Nominatim API"]
    Flyway["Flyway Migrations"]

    Client --> Security
    Persistence --> Database
    Flyway --> Database
    Nominatim --> External
```

The diagram represents the major logical components and their interactions. It is a high-level architectural view rather than a complete class dependency diagram.

## 3. Module Organization

The source code is organized by business feature under the `com.qaryati` package.

| Component | Packages | Responsibilities |
|---|---|---|
| Core and Village Management | `village`, `villagename`, `nearbyplace`, `governorate`, `source` | Village identity, administrative information, alternative names, geographic relationships, sources, search, filtering, sorting, and pagination. |
| Village Content | `population`, `history`, `event`, `landmark`, `heritage`, `economy`, `facility` | Population records, historical information, landmarks, cultural heritage, economic activities, and public facilities. |
| Security and Data Governance | `user`, `verification`, `conflict`, `audit`, `config` | Authentication, authorization, account management, verification reviews, conflict resolution, and audit records. |
| External Integration | `integration`, `integration.provider` | External geocoding, provider abstraction, caching, rate limiting, and failure handling. |
| Shared Components | `content`, `exception` | Reusable content behavior, village existence validation, content auditing, and centralized error handling. |

These are logical module boundaries within a single deployable application, rather than independently deployed services.

## 4. Layer Responsibilities

### 4.1 Presentation Layer

REST controllers expose versioned endpoints under `/api/v1`.

Responsibilities include:

- Receiving HTTP requests.
- Binding request parameters and request bodies.
- Applying request validation.
- Delegating operations to business services.
- Returning appropriate HTTP status codes and response DTOs.

Controllers should avoid implementing persistence operations or complex business rules directly.

### 4.2 Business Logic Layer

Service classes coordinate application operations and enforce business rules.

Responsibilities include:

- Validating business constraints.
- Checking referenced villages, governorates, and sources.
- Coordinating database operations.
- Managing transaction boundaries.
- Mapping entities to response DTOs.
- Applying verification and conflict-resolution rules.
- Coordinating audit operations where implemented.

Separating business logic from HTTP handling improves maintainability and allows services to be tested independently.

### 4.3 Persistence Layer

The persistence layer uses Spring Data JPA repositories and selected direct SQL operations through JdbcTemplate.

JPA is used for standard persistence operations, entity mapping, and repository-based queries.

Direct SQL is used where explicit database access is useful, including selected existence checks and cross-module operations.

Database-level constraints complement application validation and protect data integrity.

### 4.4 Data Layer

PostgreSQL stores the structured village information, source metadata, user accounts, verification records, conflicts, and audit logs.

Flyway manages version-controlled database migrations.

The database schema includes primary keys, foreign keys, unique constraints, check constraints, and indexes.

### 4.5 Cross-Cutting Components

Shared components reduce duplicated implementation across business features.

- Spring Security handles authentication and authorization.
- Bean Validation supports request validation.
- GlobalExceptionHandler centralizes application error handling.
- JsonAuthenticationEntryPoint provides structured authentication errors.
- VillageGuard supports reusable village existence checks.
- VillageContent provides shared content persistence fields.
- ContentAuditor supports reusable auditing operations.
- AuditLogService records supported application changes.

## 5. Dependency Direction

The intended primary dependency direction is:

```text
REST Controller
      |
      v
Business Service
      |
      v
Repository / Persistence Access
      |
      v
PostgreSQL
```

Feature packages may depend on other packages when required to enforce business relationships.

The following dependencies are present in the implemented source code:

| Dependent Component | Dependency | Purpose |
|---|---|---|
| Village | Governorate, Source and ContentAuditor | Validate references and audit village changes. |
| Village Names | Village, Source and ContentAuditor | Associate alternative names with villages and sources, and audit creation. |
| Nearby Places | Village and ContentAuditor | Validate geographic relationships and audit creation. |
| Village Content Modules | Content and Source | Reuse shared content behavior and source validation. |
| ContentAuditor | Audit | Record content changes. |
| VillageContent | Source | Associate content with documented references. |
| Verification | User and Audit | Identify reviewers and record verification decisions. |
| Conflict | User and Audit | Identify resolving users and record conflict operations. |
| User | Audit | Record supported account-management changes. |
| Audit | User | Resolve the actor associated with an audit operation. |
| Security Configuration | User | Load authentication information. |
| Nominatim Provider | GeocodingProvider | Implement the external integration contract. |

The user and audit packages have a mutual package-level dependency. This does not necessarily imply a circular Spring bean dependency, but it represents coupling that should be monitored as the system evolves.

The global exception handler also depends on selected feature-specific exception types.

Future extensions should preserve clear responsibilities and avoid unnecessary dependencies between unrelated features.

## 6. Architecture Alternatives and Trade-offs

### 6.1 Traditional Layered Monolith with Package-by-Layer

This alternative organizes the entire application into global controller, service, repository, and entity packages.

Advantages:

- Simple and familiar organization.
- Straightforward separation of technical layers.
- Low deployment complexity.

Disadvantages:

- Files belonging to the same business feature are distributed across multiple packages.
- Feature ownership becomes less obvious as the application grows.
- Changes may require navigating several unrelated package structures.

This alternative was not selected because Qaryati contains multiple distinct business features developed by different team members.

### 6.2 Microservices Architecture

This alternative would divide the system into independently deployable services, such as village management, content management, security, and external integration.

Advantages:

- Independent deployment.
- Independent scaling of individual services.
- Stronger runtime isolation.

Disadvantages:

- Increased deployment and infrastructure complexity.
- Network communication and distributed failure handling.
- More complicated data consistency and transaction management.
- Additional monitoring and operational requirements.

Microservices were not selected because the project scope and team size do not justify distributed-system complexity.

### 6.3 Hexagonal Architecture

Hexagonal Architecture separates application logic from external infrastructure through ports and adapters.

Advantages:

- Strong separation between business logic and infrastructure.
- Improved replacement of external implementations.
- Easier isolated testing of application logic.

Disadvantages:

- Additional interfaces, adapters, and mapping code.
- Greater initial implementation effort.
- Potential overengineering for straightforward CRUD operations.

Qaryati does not implement a complete Hexagonal Architecture. However, the geocoding provider interface applies a similar abstraction principle to isolate the external service implementation.

### 6.4 Selected Architecture

The selected architecture is a layered modular monolith organized by business feature.

It provides:

- Clear feature ownership.
- Cohesive business packages.
- Separation of HTTP handling, business logic, and persistence.
- Straightforward database transactions.
- A single deployable backend.
- Practical support for independent feature development and testing.

The main trade-off is that module boundaries are logical rather than enforced by separate deployment units. Developers must therefore maintain dependency discipline.

## 7. Technology Stack and Justification

| Technology | Version / Implementation | Justification |
|---|---|---|
| Java | 21 | Strong static typing, mature tooling, object-oriented design support, and long-term support. |
| Spring Boot | 4.1.2 | Integrated backend configuration, dependency injection, testing support, and reduced infrastructure boilerplate. |
| Spring MVC | Spring Boot managed | Supports REST controllers, HTTP request handling, JSON responses, and validation. |
| Spring Data JPA | Spring Boot managed | Reduces repetitive persistence code and supports entity mapping, repository queries, and pagination. |
| JdbcTemplate | Spring JDBC | Provides direct SQL access for selected operations requiring explicit queries. |
| PostgreSQL | 17 | Supports relational integrity, transactions, constraints, indexing, and JSONB audit data. |
| Flyway | Spring Boot managed | Provides repeatable and version-controlled database schema evolution. |
| Spring Security | Spring Boot managed | Supports authentication, authorization, role-based access control, and password encoding. |
| BCrypt | Spring Security | Provides adaptive password hashing instead of plaintext password storage. |
| Bean Validation | Spring Boot managed | Supports declarative request validation and reduces repeated validation code. |
| Spring Cache + Caffeine | Bounded in-memory cache (1,000 entries, 24 h expiry) | Reduces repeated external geocoding requests without introducing additional infrastructure. |
| Maven | Maven Wrapper | Provides reproducible dependency management, compilation, packaging, and test execution. |
| Docker Compose | Application and database containers | Simplifies local deployment and provides a consistent execution environment. |
| JUnit and Spring Boot Test | Spring Boot managed | Supports unit, repository, controller, security, and integration testing. |
| Mockito | Spring Boot test dependencies | Supports isolated testing by replacing selected dependencies with mocks. |
| Apidog / OpenAPI | OpenAPI documentation | Provides an API contract for endpoint discovery, testing, and integration. |
| k6 | Performance testing tool | Supports repeatable workload testing and measurement of latency, throughput, and error rates. |
| Nominatim | External geocoding provider | Provides geographic coordinate lookup through an isolated external integration. |

Spring Boot Actuator is also included as an application dependency to support operational capabilities. Its presence does not imply that all monitoring endpoints are enabled or publicly exposed.

## 8. Technology Selection Alternatives

### 8.1 Backend Framework

Spring Boot was selected instead of alternatives such as Express.js, NestJS, Django REST Framework, or FastAPI.

The selection is justified by Java's static typing, Spring's dependency injection, integrated security, transaction management, persistence support, and mature testing ecosystem.

The trade-off is that Spring Boot may require more memory and framework configuration than a lightweight backend framework.

### 8.2 Database

PostgreSQL was selected instead of a document-oriented database because Qaryati contains strongly related entities, including villages, sources, population records, users, and verification records.

Relational constraints and transactions are important for maintaining consistency.

PostgreSQL also provides JSONB support for flexible audit snapshots without requiring a separate document database.

### 8.3 Persistence Strategy

A combined ORM and selected direct SQL approach was selected.

Using ORM for every operation would simplify the persistence model but could reduce control over selected queries.

Using direct SQL for every operation would provide greater control but increase repetitive mapping and persistence code.

Combining the two approaches balances development efficiency and explicit database access.

## 9. Database Design and Integrity

The implemented database contains 16 business tables.

The final database design is documented in:

- [Initial Database ERD](initial-database-erd.pdf)
- [Final Database ERD](final-database-erd.pdf)

The initial ERD documents the original design baseline, while the final ERD reflects the implemented schema after Flyway migration V30.

Important modeling decisions include:

- Separating source metadata from village and content records.
- Using foreign keys to preserve relational integrity.
- Allowing multiple historical population records for each village.
- Preserving population claims from different sources.
- Preventing duplicate population records with the same village, year, record type, and source.
- Restricting each village to a maximum of one historical overview.
- Allowing nearby places to reference existing villages optionally.
- Validating coordinate ranges and coordinate pairs.
- Preventing negative population counts and distances.
- Preserving conflicting claims rather than silently overwriting them.
- Using JSONB for flexible audit snapshots.

The Flyway metadata table is intentionally excluded from the business ERD.

The polymorphic record references used in verification, conflict, and audit records are not represented as direct foreign keys to every possible target table.

## 10. DTOs, Validation, and Error Handling

Feature-specific request and response DTOs separate the public API contract from internal persistence entities.

This reduces accidental exposure of internal fields and allows the API representation to evolve independently from the database model.

Validation is performed at multiple levels:

1. Request validation through Bean Validation.
2. Business-rule validation in service classes.
3. Database validation through relational constraints.

GlobalExceptionHandler centralizes application exception handling, while JsonAuthenticationEntryPoint handles authentication-related responses.

Village pagination uses Spring Data's DTO-based page serialization to provide a stable JSON response structure instead of exposing the internal PageImpl representation.

## 11. Transaction Management and Consistency

Service-level transaction boundaries support consistent business operations.

Read-only transactions are used where appropriate for retrieval operations.

Write transactions coordinate related database changes, including supported audit operations. Village creation, update and deletion, alternative village name creation, and nearby place creation reuse ContentAuditor within service-level transactions. Village updates reset verification status to PENDING and capture previous and updated data snapshots.

Database constraints provide an additional integrity guarantee when application-level validation is insufficient.

Verification and conflict-resolution operations preserve review and resolution information rather than silently replacing documented claims.

## 12. Indexing and Query Optimization

Database indexes support frequently used access patterns.

Examples include:

| Index | Purpose |
|---|---|
| `idx_village_gov_name` | Governorate-based village lookup. |
| `idx_village_name_en` | English-name lookup and ordering where applicable. |
| `idx_population_village_year` | Population history retrieval by village and year. |
| `idx_historical_events_village_year` | Historical event retrieval by village and year. |
| `idx_village_names_village_id` | Alternative-name retrieval. |
| `idx_nearby_places_village_id` | Nearby-place retrieval. |
| `idx_landmarks_village_id` | Landmark retrieval by village. |
| `idx_cultural_heritage_village_id` | Cultural heritage retrieval. |
| `idx_economic_activities_village_id` | Economic activity retrieval. |
| `idx_facilities_village_id` | Facility retrieval. |
| `idx_verification_target` | Verification record lookup. |
| `idx_audit_target` | Audit lookup by entity type and identifier. |
| `idx_audit_created_at` | Time-based audit retrieval. |
| `idx_data_conflicts_village_status` | Conflict lookup by village and status. |

Migration V30 introduced additional content indexes and a composite population uniqueness constraint.

The existence of an index does not guarantee that every query uses it. Actual performance improvements depend on query structure, dataset size, selectivity, and PostgreSQL execution plans.

Measured performance results and optimization evidence are documented separately.

## 13. External Integration Architecture

The external geocoding functionality is isolated through the GeocodingProvider interface.

GeocodingService coordinates geocoding operations, while NominatimGeocodingProvider implements communication with the external provider.

This design allows the provider implementation to be replaced without redesigning the public API or unrelated business modules.

Caching, timeout handling, retry behavior, and rate limiting reduce unnecessary external requests and improve resilience.

The detailed integration decisions are documented in the corresponding ADRs.

The current in-memory cache is suitable for the single-instance deployment. A distributed cache could be considered if multiple application instances are required in the future.

## 14. Deployment Architecture

```mermaid
flowchart LR
    Client["API Client"]

    subgraph Docker["Docker Compose Environment"]
        App["Qaryati Application"]
        DB[("PostgreSQL 17")]
        Volume[("Persistent Database Volume")]

        App -->|"JDBC - db:5432"| DB
        DB --- Volume
    end

    External["Nominatim API"]

    Client -->|"HTTP - localhost:8081"| App
    App -->|"External HTTPS Requests"| External
```

The backend and database run in separate containers.

The application uses the internal Docker network to communicate with PostgreSQL.

A persistent volume preserves database data across normal container restarts and rebuilds.

Flyway applies database migrations during application startup.

Environment variables provide database credentials and optional administrator bootstrap configuration.

The current Docker Compose configuration is intended for local development and demonstration. A production deployment would require additional operational controls, including HTTPS, restricted database exposure, and managed secrets.

### Environment Configuration Strategy

Qaryati separates development and testing configurations to prevent automated tests from modifying application data when the test profile is active and the test database is correctly configured.

- **Development:** Uses the `qaryati_db` PostgreSQL database and runs locally or through Docker Compose.
- **Testing:** Uses `application-test.properties` and a separate `qaryati_test_db` database. The database URL can be overridden through `QARYATI_TEST_DB_URL`.
- **Production:** A dedicated production configuration is not currently provided. Production deployment would require HTTPS, restricted database access, secure secret management and appropriate operational monitoring.

Database passwords are externalized through environment configuration rather than hardcoded in application properties.

Flyway manages schema changes, while Hibernate automatic schema modification is disabled. Open Session in View is also disabled to maintain explicit persistence and transaction boundaries.

## 15. Testability and Quality Assurance

The layered design supports different testing levels:

- Unit tests for isolated business rules.
- Repository tests for persistence behavior.
- Controller tests for REST contracts and validation.
- Security tests for authentication and authorization.
- Integration tests for interactions between application components and PostgreSQL.
- External integration tests using controlled dependencies where appropriate.
- k6 performance tests for representative API workloads.

The test environment uses a separate database to avoid modifying development data.

Maven provides a consistent test execution process through the Maven Wrapper. The integrated develop branch successfully passed all 265 automated tests with zero failures, errors or skipped tests on November 29, 2026.

### Mocking and Test Data Strategy

Unit tests use JUnit 5 and Mockito to isolate service-layer business logic from external dependencies, including repositories and audit components.

Mocking allows validation rules, pagination, sorting, business logic and error conditions to be tested independently without requiring a database connection.

Integration tests complement unit tests by using a separate PostgreSQL database (`qaryati_test_db`) to validate database interactions, persistence, security, verification workflows and audit behavior.

Flyway manages the database schema in both development and testing environments, reducing inconsistencies between environments.

The real village dataset is intended for demonstration and manual API testing rather than being a prerequisite for isolated unit tests.

## 16. Architectural Limitations and Future Improvements

The current architecture is appropriate for the project's scope, but the following areas should be monitored:

- Package boundaries are logical and are not enforced by independent deployment units.
- User and audit packages have mutual package-level dependencies.
- The in-memory cache is local to a single application instance.
- HTTP Basic authentication requires HTTPS in production.
- Core audit coverage has been verified through automated PostgreSQL integration tests. Request correlation remains an area for further verification.
- Some search patterns may require more specialized indexing for larger datasets.
- Additional monitoring and deployment hardening would be required for production operation.

These limitations are documented to make the architectural trade-offs explicit rather than presenting the system as production-ready without supporting evidence.

## 17. Related Documentation

- [Project README](../README.md)
- [Final Database ERD](final-database-erd.pdf)
- [Content Modules](content-modules.md)
- [Security and Verification](security-and-verification.md)
- [Architecture Decision Records](adr/)
- [API Documentation](api/qaryati-openapi.yaml)

The architecture documentation complements the API contract, database migrations, performance reports, security documentation, and architecture decision records.
