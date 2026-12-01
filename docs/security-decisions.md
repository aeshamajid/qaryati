# Security and Operational Decisions

This document records the security and operational decisions behind Qaryati and the reasons for each one.
Implementation details are in [Security, verification, conflicts and audit](security-and-verification.md),
and the authentication performance decision is in [ADR-004](adr/ADR-004-authentication-check-caching.md).

## 1. Authentication: HTTP Basic, Stateless

**Decision.** Clients authenticate with HTTP Basic (email and password) on every request. Passwords are
stored as BCrypt hashes. The API uses `SessionCreationPolicy.STATELESS`, so no HTTP session or session
cookie is created.

**Why.**
- The API is consumed by API clients (Apidog, curl, k6, scripts), not by a browser front end, so there
  is no login page and no session to manage.
- HTTP Basic is built into Spring Security and every HTTP client, and it keeps the project focused on
  the domain (villages, content, verification) instead of token infrastructure.
- Stateless requests make each request independent, which keeps horizontal scaling simple.

**Trade-off.** Credentials travel with every request, so HTTPS is mandatory outside local development
(see section 6). BCrypt on every request was the main performance bottleneck; successful checks are
cached for 5 minutes ([ADR-004](adr/ADR-004-authentication-check-caching.md)).

**Alternative considered.** JWT bearer tokens. Rejected for the current scope because they add token
issuing, signing keys, expiry, refresh and revocation, which a single API with API clients does not need.

## 2. Token Lifetime

**Decision.** Not applicable. Qaryati issues no tokens: there is no access token, refresh token or
session to expire.

What controls access over time instead:
- Credentials are checked on every request.
- The user is loaded on every request, so disabling an account or changing its role takes effect immediately.
- A successful password check is cached for at most 5 minutes; changing the password invalidates it.
- Failed checks are never cached.

If JWT is introduced later, short-lived access tokens (for example 15 minutes) with refresh tokens and
server-side revocation would be the starting point.

## 3. CSRF

**Decision.** CSRF protection is disabled.

**Why.** CSRF attacks rely on a browser automatically sending a session cookie. The API is stateless and
sets no authentication cookie, so there is nothing for a forged request to reuse.

## 4. CORS

**Decision.** CORS is not enabled. No cross-origin headers are returned, so browsers block
cross-origin JavaScript calls to the API.

**Why.** There is no browser front end in the project scope. The API's clients are not browsers, and
CORS only applies to browsers. Keeping it closed is the secure default.

**If a front end is added.** Configure a `CorsConfigurationSource` in `SecurityConfig` that allows only
the front end's exact origin(s), the methods it uses and the `Authorization` header. Never use `*` as an
allowed origin together with credentials.

## 5. Rate Limiting

**Decision.**
- **Outbound:** calls to Nominatim are limited to one request per second, as its usage policy requires
  (`NominatimRateLimiter`, see [ADR-002](adr/ADR-002-geocoding-resilience.md)).
- **Inbound:** API-wide rate limiting is not implemented.

**Why.** The project runs locally for development and demonstration, with a small number of known
users. All write operations require an authenticated `ADMIN` or `EDITOR`, and failed password checks are
not cached, so each guess still costs a full BCrypt check.

**For production.** Add rate limiting at the edge (reverse proxy or API gateway, for example Nginx
`limit_req`), or in the application per user and per IP (for example Bucket4j), returning `429 Too Many Requests`.

## 6. Transport Security

**Decision.** The Docker setup serves plain HTTP on port 8081 for local development only.

**Why.** HTTP Basic sends credentials Base64-encoded, not encrypted, on every request. Any deployment
beyond a local machine must terminate TLS (HTTPS) in front of the application, and the database port
must not be exposed publicly.

## 7. Configuration and Environments

| Environment | How it is configured |
|---|---|
| Docker (default) | `compose.yaml` starts PostgreSQL and the application; values come from `.env` (database password, initial administrator) |
| Local development | Application run from IntelliJ or Maven against the Docker database on port 5433; the initial administrator needs real environment variables |
| Tests | `test` profile and a separate `qaryati_test_db` database; `QARYATI_TEST_DB_URL` overrides the URL |

**Secrets.** No credentials are stored in the source code. `.env` is ignored by Git, and `.env.example`
documents the required variables without real values. The initial `ADMIN` is created only when the
`users` table is empty.

**Schema.** Flyway owns the schema in every environment; migrations are never edited after they are merged.

## 8. Logging and Traceability

- Every response carries an `X-Request-ID` header, and the same ID is stored in the audit log entry of
  any change made by that request, so a change can be traced back to its request.
- Audit logs record the acting user, the action, and the data before and after the change.
- Passwords and password hashes are never written to logs or audit snapshots.
- Default security headers are kept (`X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`,
  `Cache-Control: no-store`).