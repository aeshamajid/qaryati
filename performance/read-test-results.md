# Qaryati - Read Performance Test Results

## 1. Test Overview

The read performance test was executed using k6 to evaluate the response time and reliability of the Qaryati read endpoints.

**Tool:** k6 v2.4.0
**Script:** `performance/read-test.js`
**Base URL:** http://localhost:8081
**Authentication:** None (read endpoints are public)
**Maximum Virtual Users:** 5
**Test Duration:** 2 minutes (30s ramp-up, 1m at 5 VUs, 30s ramp-down)
**Date:** 2026-11-28, after merging `develop` (security, verification and audit enabled)

## 2. Tested Endpoints

- GET /api/v1/governorates
- GET /api/v1/sources

## 3. Test Results

| Metric | Result |
|---|---:|
| Total Iterations | 461 |
| Total Checks | 922 |
| Check Success Rate | 100% |
| HTTP Request Failure Rate | 0% |
| Average Response Time | 6.72 ms |
| Median Response Time | 5.30 ms |
| 90th Percentile | 11.27 ms |
| 95th Percentile | 14.68 ms |
| Maximum Response Time | 78.78 ms |

**Thresholds:** `http_req_failed < 1%` ✓, `p(95) < 500 ms` ✓

An earlier run, made before `develop` was merged, measured a 95th percentile of 8.11 ms.
The small increase is most likely due to the security filter chain that now processes every request,
and stays far below the threshold.

## 4. Conclusion

The read performance test completed successfully.

All checks passed, and no HTTP request failures were recorded during the test. The 95th percentile response time was 14.68 ms, indicating fast responses under the tested load of up to five virtual users.

These results represent the local development environment and should not be considered production performance measurements.

## 5. How to Run

```bash
k6 run performance/read-test.js
```
