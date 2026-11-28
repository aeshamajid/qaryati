# Qaryati - Write Performance Test Results

## 1. Test Overview

The write performance test was executed using k6 to evaluate the response time and reliability of the Qaryati content write endpoints with authentication enabled.

**Tool:** k6 v2.4.0
**Script:** `performance/write-test.js`
**Base URL:** http://localhost:8081
**Authentication:** HTTP Basic Auth with an `ADMIN` account (passed with `-e ADMIN_EMAIL=... -e ADMIN_PASSWORD=...`)
**Maximum Virtual Users:** 5
**Test Duration:** 2 minutes (30s ramp-up, 1m at 5 VUs, 30s ramp-down)
**Date:** 2026-11-28, after merging `develop` (security, verification and audit enabled)

## 2. Test Scenario

`setup()` creates a dedicated test village, and `teardown()` deletes it, so existing data is not changed.
Each iteration performs a full create, update and delete cycle:

1. `POST /api/v1/villages/{villageId}/population-records` → 201
2. `PUT /api/v1/villages/{villageId}/population-records/{id}` → 200
3. `DELETE /api/v1/villages/{villageId}/population-records/{id}` → 204
4. `POST /api/v1/villages/{villageId}/historical-events` → 201
5. `DELETE /api/v1/villages/{villageId}/historical-events/{id}` → 204

Each virtual user writes a different reference year, so concurrent users do not hit the unique
population-record constraint.

## 3. Test Results

| Metric | Result |
|---|---:|
| Total Iterations | 291 |
| Total HTTP Requests | 1,459 |
| Total Checks | 1,455 |
| Check Success Rate | 100% |
| HTTP Request Failure Rate | 0% |
| Average Response Time | 121.20 ms |
| Median Response Time | 115.61 ms |
| 90th Percentile | 148.79 ms |
| 95th Percentile | 165.17 ms |
| Maximum Response Time | 235.38 ms |

**Thresholds:** `http_req_failed < 1%` ✓, `p(95) < 500 ms` ✓, `checks > 99%` ✓

After the test, the database contained no leftover test village, population records or events.
The audit log recorded every write: 582 `CREATE`, 291 `UPDATE` and 582 `DELETE` entries.

## 4. Analysis

Write requests are slower than reads (p95 165 ms compared with 15 ms) for two expected reasons:

- **Password verification on every request.** HTTP Basic Auth is stateless, so each request checks
  the password hash with BCrypt. This deliberately slow hashing accounts for most of the
  roughly 100 ms per request.
- **Audit logging.** Every create, update and delete also inserts an audit record in the same transaction.

This is acceptable for an editorial workload: content is written by a small number of editors,
while most traffic is public reads.

## 5. Conclusion

The write performance test completed successfully. All checks passed, no requests failed, and the
95th percentile response time (165 ms) stayed well below the 500 ms threshold under five concurrent
authenticated users.

These results represent the local development environment and should not be considered production performance measurements.

## 6. How to Run

```bash
# 1. Seed a governorate and a source (local database only)
docker exec -i qaryati-postgres psql -U qaryati_user -d qaryati_db < scripts/dev-seed-content.sql

# 2. Start the application (see README), then run:
k6 run -e ADMIN_EMAIL=<admin email> -e ADMIN_PASSWORD=<admin password> performance/write-test.js
```
