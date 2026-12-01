# Security, Verification, Data Conflicts and Audit

This document describes how Qaryati authenticates users, which roles can do what, and how data quality is managed through verification reviews, data conflicts and audit logs.

## 1. Authentication

- **HTTP Basic authentication.** Clients send the user's email and password with each request.
- **Users are stored in the database** (`users` table). `CustomUserDetailsService` loads a user by email, and a `DaoAuthenticationProvider` checks the password.
- **Passwords are hashed with BCrypt** (`PasswordConfig`); plain-text passwords are never stored or returned.
- **Inactive accounts cannot log in.** An administrator can deactivate an account without deleting it.
- **Initial administrator.** On startup, if the users table is empty and the `QARYATI_ADMIN_EMAIL` and `QARYATI_ADMIN_PASSWORD` environment variables are set, `BootstrapAdminRunner` creates the first ADMIN account. Administrator credentials are never stored in the source code.
- **CSRF protection is disabled** because the API is used by non-browser clients that send credentials explicitly with each request.
- **Stateless session management.** The API uses `SessionCreationPolicy.STATELESS`, so the server does not create or maintain HTTP sessions for authentication. Each request must include its authentication credentials.

## 2. Roles and permissions

| Role | Purpose |
|---|---|
| `ADMIN` | Manages users, can perform every operation, reads audit logs |
| `EDITOR` | Creates and edits village information, reports data conflicts |
| `REVIEWER` | Verifies information and resolves data conflicts |

Anonymous visitors can read public village information.

| Operation | Anonymous | EDITOR | REVIEWER | ADMIN |
|---|---|---|---|---|
| Read villages, sources, governorates and village content | ✅ | ✅ | ✅ | ✅ |
| Create / update villages | ❌ | ✅ | ❌ | ✅ |
| Delete villages | ❌ | ❌ | ❌ | ✅ |
| Create / update village content | ❌ | ✅ | ❌ | ✅ |
| Delete village content | ❌ | ❌ | ❌ | ✅ |
| Create and read verification reviews | ❌ | ❌ | ✅ | ✅ |
| Report a data conflict | ❌ | ✅ | ❌ | ✅ |
| Read and resolve data conflicts | ❌ | ❌ | ✅ | ✅ |
| Manage users | ❌ | ❌ | ❌ | ✅ |
| Read audit logs | ❌ | ❌ | ❌ | ✅ |

Rules are enforced in two layers:

- `SecurityConfig` defines which `GET` endpoints are public; every other request must be authenticated.
- `@EnableMethodSecurity` with `@PreAuthorize` on controller methods checks the user's role.

Unauthenticated requests receive **401**, and authenticated users without the required role receive **403**, both in the shared JSON error format.

## 3. User management

Base path: `/api/v1/users` (ADMIN only)

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/v1/users` | Create a user with a role (201) |
| `GET` | `/api/v1/users` | List users |
| `GET` | `/api/v1/users/{id}` | Get a user |
| `PUT` | `/api/v1/users/{id}` | Update name and email |
| `PATCH` | `/api/v1/users/{id}/status` | Activate or deactivate an account |
| `PATCH` | `/api/v1/users/{id}/role` | Change the user's role |

Password hashes are never included in responses.

## 4. Verification reviews

Base path: `/api/v1/verification-reviews` (ADMIN, REVIEWER)

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/v1/verification-reviews` | Review a record (201) |
| `GET` | `/api/v1/verification-reviews` | List reviews |
| `GET` | `/api/v1/verification-reviews/{id}` | Get a review |

A review references a record by `recordType` and `recordId`. Supported types: `VILLAGE`, `POPULATION_RECORD`, `VILLAGE_HISTORY`, `HISTORICAL_EVENT`, `LANDMARK`, `CULTURAL_HERITAGE`, `ECONOMIC_ACTIVITY`, `FACILITY`.

When a review is created:

1. The record must exist and belong to the given village, otherwise the request is rejected (400).
2. The reviewer is taken from the authenticated user.
3. The decision updates the record's verification status:

| Decision | Verification status |
|---|---|
| `APPROVED` | `VERIFIED` |
| `REJECTED` | `REJECTED` |
| `NEEDS_CHANGES` | `PENDING` |

4. The review itself is stored, so the full review history of a record is kept, and the action is written to the audit log.

Editing a village or an editable content record resets its verification status to `PENDING`, so changed information is reviewed again.

## 5. Data conflicts

Base path: `/api/v1/data-conflicts`

| Method | Path | Roles | Description |
|---|---|---|---|
| `POST` | `/api/v1/data-conflicts` | ADMIN, EDITOR | Report a conflict (201, status `OPEN`) |
| `GET` | `/api/v1/data-conflicts` | ADMIN, REVIEWER | List conflicts |
| `GET` | `/api/v1/data-conflicts/{id}` | ADMIN, REVIEWER | Get a conflict |
| `GET` | `/api/v1/data-conflicts/village/{villageId}` | ADMIN, REVIEWER | Conflicts of a village |
| `GET` | `/api/v1/data-conflicts/status/{status}` | ADMIN, REVIEWER | Conflicts by status |
| `PATCH` | `/api/v1/data-conflicts/{id}/resolve` | ADMIN, REVIEWER | Resolve with a note (status `RESOLVED`) |

A conflict records two different values for the same field, each with its own source (for example two population figures from different sources). Both values are kept until a reviewer resolves the conflict and explains the decision in a resolution note, together with who resolved it and when. This supports the requirement that conflicting information must be handled carefully instead of silently overwritten.

## 6. Audit logs

Base path: `/api/v1/audit-logs` (ADMIN only)

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/v1/audit-logs` | All entries |
| `GET` | `/api/v1/audit-logs/user/{userId}` | Entries by a user |
| `GET` | `/api/v1/audit-logs/entity/{entityType}/{entityId}` | History of one record |
| `GET` | `/api/v1/audit-logs/action/{action}` | Entries by action |

Each entry stores the acting user, the entity type and id, the action, the old and new values as JSON, a request ID field and a timestamp.

Recorded actions include user management, verification reviews (`VERIFICATION_REVIEW`), data conflict operations, and supported create/update/delete operations on village content (`CREATE`, `UPDATE`, `DELETE`). Core audit coverage includes village creation, update and deletion, alternative village name creation, and nearby place creation.

The acting user is resolved from the security context by `AuditLogService`.

Core audit operations reuse the shared `ContentAuditor` component and participate in service-level transactions. Village updates capture previous and updated snapshots, while deletions capture the previous state.

**Request ID correlation** is implemented using `RequestIdFilter`. The filter accepts an incoming `X-Request-ID` header or generates a UUID when one is not provided. It adds the request ID to the response header and makes it available to `AuditLogService`, which stores it in the audit log.

Request ID correlation has been tested end to end, including checking the response header and the corresponding database record.

## 7. Error handling

All errors use the shared JSON format produced by `GlobalExceptionHandler` and `JsonAuthenticationEntryPoint`:

```json
{
  "timestamp": "2026-11-28T15:00:00",
  "status": 403,
  "error": "Forbidden",
  "message": "You do not have permission to perform this action",
  "path": "/api/v1/users",
  "fieldErrors": []
}
```

## 8. Rate Limiting

The Nominatim geocoding integration uses `NominatimRateLimiter` to limit requests to one request per second, respecting the external service's usage policy.

This rate limiter applies only to Nominatim requests. API-wide rate limiting for Qaryati endpoints is not currently implemented.

## 9. Testing

| Test class | What it covers |
|---|---|
| `UserControllerTest` | User management and ADMIN-only access |
| `VerificationReviewControllerTest` | Review creation and role checks |
| `DataConflictControllerTest` | Creating, listing and resolving conflicts, role checks |
| `AuditLogControllerTest` | ADMIN-only access to audit logs |
| `ContentVerificationIntegrationTest` | Review decisions update content records |
| `ContentSecurityIntegrationTest` | Public reads and role-based writes on content endpoints |
| `ErrorFormatIntegrationTest` | 401, 403, 404 and validation errors use the shared format |
| `CoreAuditIntegrationTest` | Core audit records, actor identification, data snapshots and village verification reset using PostgreSQL |

Security tests use `@WithMockUser` for roles and seed the users, villages and sources they need, so they run on any machine.