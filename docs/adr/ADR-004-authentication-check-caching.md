# ADR-004: Caching Successful Password Checks for HTTP Basic

## Status
Accepted

## Context
The API uses stateless HTTP Basic authentication: the client sends the email and password with every
request. Passwords are stored as BCrypt hashes (cost 10).

Load testing with k6 and profiling with Java Flight Recorder showed that BCrypt verification was the
bottleneck for every authenticated request:

- The same endpoint took 2.22 ms on average anonymously and 138.11 ms with authentication
  (first measurement, 2026-11-29).
- 98–100% of the request-thread CPU samples in the authenticated phase were inside `BCrypt.key`.

The details are in [performance/optimization-results.md](../../performance/optimization-results.md).

## Decision
We replaced the standard `DaoAuthenticationProvider` with `CachingDaoAuthenticationProvider`, which
remembers a successful password check for 5 minutes:

- The user is still loaded from the database on every request, and the account checks (such as
  disabled accounts) still run.
- A cached check is used only while the stored password hash is unchanged, so a password change
  invalidates it.
- Failed checks are never cached.
- The cache stores an HMAC-SHA256 of the password, with a random key kept only in memory, never the
  password itself.
- The cache holds at most 1,000 entries.

## Consequences

### Positive
- Authenticated requests: the average dropped from 148.14 ms to 4.84 ms, the p95 from 200.37 ms to
  9.93 ms, and throughput rose 30 times. These are the final measurements on the integrated code.
- Write workload: the average dropped from 84.78 ms to 8.60 ms, and the p95 from 93.63 ms to 13.43 ms.
- No change to the API contract, the clients or the stored password hashes.
- Brute-force attempts stay as slow as before.

### Negative
- For up to 5 minutes after a successful login, a valid password is checked against an in-memory
  digest rather than BCrypt. An attacker who can read the server's memory could compare guesses
  against the digest. That attacker could also read the passwords from incoming requests directly.
- Each application instance has its own cache.
- One more security component to maintain and test.

## Alternatives Considered
- **Lower BCrypt cost:** rejected, because it weakens stored-password protection if the database leaks.
- **Session cookies or JWT tokens:** these remove the repeated password check, but they change the API
  contract and the security design, and they need logout and expiry handling. Rejected for this stage
  of the project.
- **Spring's `UserCache`:** this caches the loaded user, not the password check, so BCrypt would still
  run. It would also delay disabling a user. Rejected.

## References
- https://docs.spring.io/spring-security/reference/servlet/authentication/passwords/basic.html
- https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html
