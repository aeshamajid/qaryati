# Village Content Modules

This document describes the village content modules of Qaryati: population records, village history, historical events, landmarks, cultural heritage, economic activities and public facilities.

## 1. Scope

| Module | Package | Purpose |
|---|---|---|
| Population records | `population` | Population of a village over time, with the source of each figure |
| Village history | `history` | One historical overview per village |
| Historical events | `event` | Timeline of dated or undated events |
| Landmarks | `landmark` | Springs, archaeological sites, traditional buildings, religious sites, viewpoints |
| Cultural heritage | `heritage` | Crafts, foods, agricultural practices, dress, folk art, customs |
| Economic activities | `economy` | Crops, livestock, crafts, industries, trade, tourism |
| Facilities | `facility` | Schools, clinics, libraries, community centers, parks, sports facilities |

Facilities are supporting context only; the system does not manage services or complaints.

## 2. Data model

All content tables share the same three columns, mapped once in the `VillageContent` base entity (`@MappedSuperclass`):

| Column | Meaning |
|---|---|
| `village_id` | The village the record belongs to |
| `source_id` | The source of the information (required) |
| `verification_status` | `PENDING`, `VERIFIED` or `REJECTED` |

```mermaid
erDiagram
    VILLAGES ||--o{ POPULATION_RECORDS : has
    VILLAGES ||--o| VILLAGE_HISTORY : has
    VILLAGES ||--o{ HISTORICAL_EVENTS : has
    VILLAGES ||--o{ LANDMARKS : has
    VILLAGES ||--o{ CULTURAL_HERITAGE : has
    VILLAGES ||--o{ ECONOMIC_ACTIVITIES : has
    VILLAGES ||--o{ FACILITIES : has
    SOURCES ||--o{ POPULATION_RECORDS : supports
    SOURCES ||--o{ VILLAGE_HISTORY : supports
    SOURCES ||--o{ HISTORICAL_EVENTS : supports
    SOURCES ||--o{ LANDMARKS : supports
    SOURCES ||--o{ CULTURAL_HERITAGE : supports
    SOURCES ||--o{ ECONOMIC_ACTIVITIES : supports
    SOURCES ||--o{ FACILITIES : supports
```

### Modeling decisions

- **Population as history, not a single number.** Each record has a reference year, a count, a record type (`CENSUS`, `ESTIMATE`, `PROJECTION`) and a source.
- **Conflicting data is kept, not overwritten.** Several records for the same village and year are allowed when they come from different sources or have different types. Only an exact duplicate (same village, year, type and source) is rejected, by a database unique constraint added in `V30`.
- **One overview per village.** `village_history.village_id` is unique, so the API exposes a single `PUT` upsert instead of a collection.
- **Optional and BCE years.** `historical_events.event_year` may be empty (date unknown) or negative (BCE). Future years are rejected.
- **Paired coordinates.** Landmark latitude and longitude are optional but must be provided together; this is checked in the service and enforced by a database check constraint. They are stored as `DECIMAL(9,6)` and mapped to `BigDecimal` to keep the exact value.
- **Types as enums.** Landmark, heritage, activity, facility and population record types are Java enums stored as strings, so invalid values are rejected at the API boundary.
- **Indexes on `village_id`.** PostgreSQL does not index foreign keys automatically; `V30` adds indexes on `village_id` for all content tables, since every endpoint filters by village.

## 3. REST API

All endpoints are under `/api/v1/villages/{villageId}/`.

| Module | Path | Endpoints |
|---|---|---|
| Population records | `population-records` | `GET` (ordered by year), `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}` |
| Village history | `history` | `GET`, `PUT` (201 created / 200 replaced), `DELETE` |
| Historical events | `historical-events` | `GET` (timeline), `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}` |
| Landmarks | `landmarks` | `GET?type=`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}` |
| Cultural heritage | `cultural-heritage` | `GET?type=`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}` |
| Economic activities | `economic-activities` | `GET?type=`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}` |
| Facilities | `facilities` | `GET?type=`, `GET /{id}`, `POST`, `PUT /{id}`, `DELETE /{id}` |

### Ordering and filtering

- Population history is ordered by reference year.
- The event timeline is ordered by year, with undated events last (`NULLS LAST`).
- Landmarks, heritage, economic activities and facilities are ordered by name and can be filtered by type, for example `GET /api/v1/villages/1/landmarks?type=SPRING`.
- Content lists are small per village, so they are not paginated; village search and listing (village module) are paginated.

### Status codes

| Status | When |
|---|---|
| 200 | Successful read or update |
| 201 | Record created (or village overview created by `PUT`) |
| 204 | Record deleted |
| 400 | Validation error, future year, unpaired coordinates, unknown source, invalid type |
| 401 | Write request without authentication |
| 403 | Authenticated user without the required role |
| 404 | Village or record not found |
| 409 | Duplicate population record (including concurrent duplicates) |

All errors use the shared JSON error format (see `GlobalExceptionHandler`), for example:

```json
{
  "timestamp": "2026-11-28T14:00:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/v1/villages/1/population-records",
  "fieldErrors": [
    { "field": "populationCount", "message": "populationCount cannot be negative" }
  ]
}
```

## 4. Access rules

| Operation | Roles |
|---|---|
| Read (`GET`) | Public, no login required |
| Create and update (`POST`, `PUT`) | `ADMIN`, `EDITOR` |
| Delete (`DELETE`) | `ADMIN` |
| Verify (verification reviews) | `ADMIN`, `REVIEWER` |

Write rules are enforced with `@PreAuthorize` on the controllers; public reading is configured in `SecurityConfig`.

## 5. Verification workflow

1. A new record starts as `PENDING`.
2. A reviewer submits a verification review (`POST /api/v1/verification-reviews`) with the record type and id. Supported content types: `POPULATION_RECORD`, `VILLAGE_HISTORY`, `HISTORICAL_EVENT`, `LANDMARK`, `CULTURAL_HERITAGE`, `ECONOMIC_ACTIVITY`, `FACILITY`.
3. The decision updates the record: `APPROVED` → `VERIFIED`, `REJECTED` → `REJECTED`, `NEEDS_CHANGES` → `PENDING`.
4. Any later edit of the record resets it to `PENDING`, so changed information is always reviewed again.

## 6. Data integrity and concurrency

- Duplicate population records are checked in the service and enforced by a unique constraint; if two requests pass the service check at the same time, the database rejects the second and the API returns 409.
- Two concurrent `PUT` requests creating the same village overview are handled the same way through the unique `village_id`.
- Each service method runs in a transaction; reads use `@Transactional(readOnly = true)`.
- The village existence check (`VillageGuard`) uses native SQL so the content modules do not depend on the village module's code.

## 7. Performance

- Sources are loaded together with the records (`@EntityGraph` / `JOIN FETCH`) to avoid N+1 queries.
- `village_id` indexes support the per-village queries used by every endpoint.

## 8. Testing

| Test type | What it covers |
|---|---|
| Unit tests (one per service) | Business rules with mocked repositories |
| `VillageContentIntegrationTest` | Real PostgreSQL: ordering, unique constraints, coordinate check, re-review after edit, type filters |
| `ContentControllerTest` | Request validation, status codes and query parameters (web layer only) |
| `ContentSecurityIntegrationTest` | Public reads and role-based writes with the real security configuration |
| `ContentVerificationIntegrationTest` | Review decisions update content records' verification status |

Integration tests seed their own data and run inside a rolled-back transaction, so they do not depend on existing data.

## 9. Manual testing

`scripts/dev-seed-content.sql` creates a governorate, a source and a village in a local database for manual testing with Postman. It is not a Flyway migration and is safe to run more than once.