# Qaryati - Performance Optimization: Before and After

## 1. Summary (final, after all team changes were merged)

Measured on 2026-11-30 on the final integrated code, which includes the Content Modules review and
the Security & Logging changes (request ID filter, stateless sessions, village role checks).
See section 5.

| | Before | After | Change |
|---|---:|---:|---:|
| Authenticated request, average | 148.14 ms | 4.84 ms | 31× faster |
| Authenticated request, p95 | 200.37 ms | 9.93 ms | 20× faster |
| Authenticated throughput (10 VUs) | 2,026 requests in 30 s | 59,981 requests in 30 s | 30× more |
| Write workload, average | 84.78 ms | 8.60 ms | 9.9× faster |
| Write workload, p95 | 93.63 ms | 13.43 ms | 7.0× faster |
| Error rate | 0% | 0% | none |

**Bottleneck:** BCrypt password verification on every authenticated request.
**Optimization:** successful password checks are cached for 5 minutes (`CachingDaoAuthenticationProvider`).
Public (anonymous) reads were not affected by the bottleneck, and their performance did not change.

## 2. Finding the Bottleneck

### 2.1 Symptom

The earlier write test ([write-test-results.md](write-test-results.md)) showed writes with a p95 of
165 ms, compared with 15 ms for reads. The difference could have come from the database, the audit
log, or authentication.

### 2.2 Isolating authentication

[`auth-overhead-test.js`](auth-overhead-test.js) calls the **same** public endpoint
(`GET /api/v1/governorates`) twice:

1. without credentials (anonymous scenario);
2. with an HTTP Basic header (authenticated scenario), which makes Spring Security authenticate the request.

The endpoint, the database query and the response are identical, so any difference is the cost of
authentication alone. Each scenario runs 10 virtual users for 30 s without pauses, and the two
scenarios never run at the same time.

| Scenario | Average | p95 | Requests in 30 s |
|---|---:|---:|---:|
| Anonymous | 2.22 ms | 4.12 ms | 128,870 |
| Authenticated | 138.11 ms | 240.59 ms | 2,173 |

Authentication made the same request about 60 times slower and reduced throughput about 59 times.

### 2.3 Root cause (profiler evidence)

The application was run locally with Java Flight Recorder (`-XX:StartFlightRecording`, profile
settings) while the same test ran against it. The CPU samples of the request threads (`http-nio-*`)
were grouped in 5-second windows:

| Phase | Request-thread samples | Samples inside BCrypt |
|---|---:|---:|
| Anonymous (0–20 s) | 533 | 0% |
| Authenticated (20–45 s) | 2,447 | 98–100% |

The top frame of 2,382 samples was `org.springframework.security.crypto.bcrypt.BCrypt.key`.

**Root cause:** HTTP Basic sends the password with every request. The default
`DaoAuthenticationProvider` checks it against the stored BCrypt hash each time. BCrypt (cost 10) is
designed to be slow. On this machine the server could perform only about 72 checks per second
under load, which limits every authenticated request. Audit logging and database access were not significant.

## 3. Optimization

`src/main/java/com/qaryati/config/CachingDaoAuthenticationProvider.java` extends the standard provider
and remembers a successful password check for 5 minutes. A repeated request from the same user with
the same password skips BCrypt.

Only the password check is cached. Security behaviour is unchanged:

| Concern | How it is handled | Test |
|---|---|---|
| Disabled user | The user is still loaded from the database on every request, and the account checks still run | `disabledUserIsRejectedEvenWithACachedCheck` |
| Role change | The roles come from the freshly loaded user | `roleChangeTakesEffectImmediately` |
| Password change | An entry is used only while the stored hash is unchanged | `passwordChangeInvalidatesTheCachedCheck` |
| Brute force | Failed checks are never cached, so every wrong password still costs a BCrypt check | `failedChecksAreNeverCached` |
| Wrong password after a login | A different password does not match the cached digest | `wrongPasswordIsRejectedEvenAfterASuccessfulLogin` |
| Stored secrets | The password itself is never stored; only an HMAC-SHA256 of it, with a random key that exists only in memory | - |
| Memory | At most 1,000 entries; entries expire after 5 minutes | `cacheSizeIsBounded`, `cachedCheckExpiresAfterTheTimeToLive` |

Alternatives that were rejected:

- **Lowering the BCrypt cost:** this weakens the protection of stored passwords if the database leaks.
- **Sessions or tokens instead of HTTP Basic:** this changes the API contract and the security design,
  which is too large a change at this stage of the project.

## 4. Before and After Tests (first round, 2026-11-29)

This first round was measured before the other team members' final changes were merged. The final
measurements are in section 5.

### 4.1 Test conditions (identical for both runs)

- Same machine (8 CPU cores, Windows 11, Docker Desktop) and the same PostgreSQL container and data:
  the real five-village dataset from `scripts/seed-real-data.sql`.
- Application started with `docker compose up -d --build app` from:
  - **Before:** `develop` at `d374d45`
  - **After:** `feature/shereen-final-performance` at `a6b6960`
- The same k6 scripts (k6 v2.4.0). An 8-second warm-up ran before each measurement, so the JIT
  compiler was warm in both runs.
- Run on 2026-11-29. Raw k6 summaries are in [`results/`](results/).

### 4.2 Authentication overhead (`auth-overhead-test.js`, 10 VUs, 30 s per scenario)

| Metric | Before (anonymous) | Before (authenticated) | After (anonymous) | After (authenticated) |
|---|---:|---:|---:|---:|
| Average | 2.22 ms | 138.11 ms | 2.51 ms | **3.07 ms** |
| Median | 2.02 ms | 124.24 ms | 2.13 ms | **2.70 ms** |
| p90 | 3.34 ms | 202.81 ms | 4.12 ms | **4.81 ms** |
| p95 | 4.12 ms | 240.59 ms | 5.07 ms | **5.72 ms** |
| Max | 23.90 ms | 376.35 ms | 45.61 ms | **28.14 ms** |
| Requests in 30 s | 128,870 | 2,173 | 113,900 | **93,804** |
| Throughput | 4,296/s | 72/s | 3,797/s | **3,127/s** |
| Error rate | 0% | 0% | 0% | 0% |

Throughput is the number of requests divided by the 30 s that each scenario ran. After the
optimization, an authenticated request costs about 0.6 ms more than an anonymous one, which is the
user lookup in the database, instead of 136 ms more. Anonymous results are within normal run-to-run variation.

### 4.3 Write workload (`write-test.js`, ramp to 5 VUs over 2 minutes, ADMIN account)

Each iteration creates, updates and deletes a population record and creates and deletes a historical
event, and then waits 1 s.

| Metric | Before | After |
|---|---:|---:|
| Iterations | 328 | 446 |
| HTTP requests | 1,644 | 2,234 |
| Throughput | 13.6 requests/s | 18.4 requests/s |
| Average | 85.14 ms | **9.60 ms** |
| Median | 85.16 ms | **7.97 ms** |
| p90 | 93.03 ms | **16.01 ms** |
| p95 | 96.56 ms | **19.33 ms** |
| Max | 247.02 ms | 170.68 ms |
| Checks passed | 100% | 100% |
| Error rate | 0% | 0% |

The write workload is paced by the 1-second pause in each iteration, so its throughput rises less than
the response time falls. The test's own teardown removed all test data in both runs.

## 5. Final Measurements After Integration (2026-11-30)

### 5.1 Why they were repeated

The Security & Logging changes add work to every request:

- a `RequestIdFilter` that creates an `X-Request-ID` and puts it in the logging MDC;
- stateless session handling;
- role checks on village writes.

The measurements were therefore repeated on the final code.

### 5.2 Code measured

| Run | Code | Content |
|---|---|---|
| Before | `2b9d3ee` | `develop` with the Content Modules review (#25) and Security & Logging (#26), without the optimization. Identical to `develop` at `052d946` |
| After | `c213925` | The same code plus this optimization. Identical to `feature/shereen-final-performance` after merging `develop` |

The same conditions as section 4.1 applied: same machine, same database and real dataset, same k6
scripts, a fresh Docker build for each run and an 8-second warm-up. All 293 automated tests passed on
the "after" code.

### 5.3 Authentication overhead (`auth-overhead-test.js`, 10 VUs, 30 s per scenario)

| Metric | Before (anonymous) | Before (authenticated) | After (anonymous) | After (authenticated) |
|---|---:|---:|---:|---:|
| Average | 4.20 ms | 148.14 ms | 5.26 ms | **4.84 ms** |
| Median | 3.23 ms | 144.31 ms | 3.44 ms | **3.74 ms** |
| p90 | 7.41 ms | 189.28 ms | 10.13 ms | **7.57 ms** |
| p95 | 9.70 ms | 200.37 ms | 14.59 ms | **9.93 ms** |
| Max | 146.00 ms | 273.57 ms | 366.76 ms | **1,160 ms** |
| Requests in 30 s | 69,076 | 2,026 | 55,322 | **59,981** |
| Throughput | 2,303/s | 68/s | 1,844/s | **1,999/s** |
| Error rate | 0% | 0% | 0% | 0% |

After the optimization, authenticated requests are as fast as anonymous ones. The single maximum
of 1.16 s in the "after" run is one outlier among 59,981 requests; p95 is 9.93 ms. Absolute
throughput is lower than in the first round for both scenarios. That is because of the extra
per-request work and normal variation between runs on a development machine.

### 5.4 Write workload (`write-test.js`, ramp to 5 VUs over 2 minutes, ADMIN account)

| Metric | Before | After |
|---|---:|---:|
| Iterations | 329 | 449 |
| HTTP requests | 1,649 | 2,249 |
| Throughput | 13.5 requests/s | 18.6 requests/s |
| Average | 84.78 ms | **8.60 ms** |
| Median | 84.21 ms | **7.90 ms** |
| p90 | 90.77 ms | **11.45 ms** |
| p95 | 93.63 ms | **13.43 ms** |
| Max | 412.65 ms | 260.50 ms |
| Checks passed | 100% | 100% |
| Error rate | 0% | 0% |

### 5.5 Discarded run

The first attempt of the final "before" write test was discarded. One request took 40.66 s, two
requests failed with "connection forcibly closed by the remote host", and the run completed only 60
iterations instead of about 330. The authentication test of the same build, run just before it, was
normal (p95 217.33 ms).

The run was repeated on the same build with no other change, and the repeat was clean: 0 errors,
p95 93.63 ms, matching the first round's 96.56 ms. The failure was therefore a temporary problem of
the local Docker environment, not of the code. The discarded run's numbers are not used anywhere.

Raw k6 summaries: `results/final-before-*.json` and `results/final-after-*.json`. The first round
is in `results/before-*.json` and `results/after-*.json`.

## 6. Limitations

- Measurements come from a local development environment, not from production hardware.
- The cache helps clients that send the same credentials repeatedly, as API clients and the k6 tests
  do. The first request of each user, and every request in the 5 minutes after a password change,
  still costs one BCrypt check.
- Each application instance keeps its own cache. With several instances, each one verifies a password
  once per 5 minutes.
- Results vary between runs on a development machine, so compare before and after within the same
  round, not across rounds.

## 7. How to Reproduce

```bash
# Real dataset (local database only)
docker cp scripts/seed-real-data.sql qaryati-postgres:/tmp/seed-real-data.sql
docker exec qaryati-postgres psql -U qaryati_user -d qaryati_db -v ON_ERROR_STOP=1 -f /tmp/seed-real-data.sql

docker compose up -d --build app

k6 run -e ADMIN_EMAIL=<admin email> -e ADMIN_PASSWORD=<admin password> \
  --summary-export performance/results/auth.json performance/auth-overhead-test.js

k6 run -e ADMIN_EMAIL=<admin email> -e ADMIN_PASSWORD=<admin password> \
  --summary-export performance/results/write.json performance/write-test.js
```

To reproduce the profile, build the jar (`./mvnw -DskipTests package`) and start it with
`java -XX:StartFlightRecording=filename=auth.jfr,settings=profile -jar target/qaryati-0.0.1-SNAPSHOT.jar --server.port=8082`.
Then run `auth-overhead-test.js` with `-e BASE_URL=http://localhost:8082` and read the samples with `jfr print --events jdk.ExecutionSample auth.jfr`.
