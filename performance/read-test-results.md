# Qaryati - Read Performance Test Results

## 1. Test Overview

The read performance test was executed using k6 to evaluate the response time and reliability of the Qaryati read endpoints.

**Tool:** k6
**Base URL:** http://localhost:8081
**Maximum Virtual Users:** 5
**Test Duration:** 2 minutes

## 2. Tested Endpoints

- GET /api/v1/governorates
- GET /api/v1/sources

## 3. Test Results

| Metric | Result |
|---|---:|
| Total Iterations | 462 |
| Total Checks | 924 |
| Check Success Rate | 100% |
| HTTP Request Failure Rate | 0% |
| Average Response Time | 5.82 ms |
| Median Response Time | 5.71 ms |
| 90th Percentile | 7.73 ms |
| 95th Percentile | 8.11 ms |
| Maximum Response Time | 21.58 ms |

## 4. Conclusion

The read performance test completed successfully.

All checks passed, and no HTTP request failures were recorded during the test. The 95th percentile response time was 8.11 ms, indicating fast responses under the tested load of up to five virtual users.

These results represent the local development environment and should not be considered production performance measurements.
