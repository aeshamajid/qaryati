# Final Village Search Integration and Performance Retest

Date: 2026-12-05

## Changes

- Added validation for village verification status.
- Invalid status values now return HTTP 400.
- Status filtering is case-insensitive.
- Extended village search to include historical and alternative names.
- Used a correlated EXISTS subquery to prevent duplicate village results.
- Preserved filtering, sorting and pagination behavior.
- Updated OpenAPI documentation.

## Automated Testing

- Total tests: 305
- Failures: 0
- Errors: 0
- Skipped: 0
- Build: SUCCESS
- Execution time: 41.252 seconds

## Docker Verification

- Application image rebuilt successfully.
- PostgreSQL container healthy.
- All 17 Flyway migrations validated.
- Database schema version: 30.
- Application startup: 7.907 seconds.

## Live API Verification

| Scenario | Result |
|---|---|
| Search Sebaste | Sebastia returned |
| Search Asiret el Hatab | Asira ash-Shamaliya returned |
| Invalid verification status | HTTP 400 |
| Lowercase status | Accepted |
| Combined search and filters | Passed |
| Pagination | Passed |
| Unified error response | Passed |
| Request correlation header | Present |

## Performance Test Conditions

- k6 version: 2.4.0
- k6 executed using Docker.
- Application and PostgreSQL running in Docker.
- Real dataset containing five villages.
- Maximum virtual users: 5
- Ramp-up: 30 seconds
- Hold: 60 seconds
- Ramp-down: 30 seconds
- Think time: 1 second per iteration
- Required p95: below 500 ms
- Required HTTP error rate: below 1%

## Performance Results

| Metric | Original | Retest | Historical Search |
|---|---:|---:|---:|
| Requests | 1344 | 1365 | 462 |
| Iterations | 448 | 455 | 462 |
| Average (ms) | 14.21 | 9.87 | 11.07 |
| Median (ms) | 12.35 | 8.64 | 11.61 |
| p90 (ms) | 22.28 | 15.06 | 13.85 |
| p95 (ms) | 27.76 | 17.71 | 15.03 |
| Maximum (ms) | 75.87 | 34.85 | 28.13 |
| Throughput (req/s) | 11.17 | 11.29 | 3.84 |
| Error rate | 0% | 0% | 0% |
| Checks passed | 100% | 100% | 100% |

All configured performance thresholds passed.

## Historical Search Correctness

All 1848 checks passed across 462 requests.

The test verifies:

- Successful HTTP responses.
- Exactly one matching village.
- Correct village identity.
- No duplicate results.
- Case-insensitive historical-name search.
- Combined search, filtering and pagination.

## Evidence

- [Original test script](village-search-test.js)
- [Original results](results/village-search.json)
- [Search retest results](results/village-search-after-integration.json)
- [Historical search script](village-historical-search-test.js)
- [Historical search results](results/village-historical-search.json)

## Limitations

The original benchmark was recorded on 2026-12-01.
Differences in hardware and execution environments may affect comparisons.
The measured latency reduction cannot be attributed solely to the search changes.

The historical scenario sends one request per iteration, while the
original scenario sends three. Their throughput is not directly comparable.

The dataset contains five villages. Larger datasets and higher concurrency
are required to evaluate scalability.

The historical-name performance test uses the two historical names in the
current dataset. Alternative-name correctness is covered by integration tests.

## Conclusion

The extended search functionality passed automated regression tests,
live API verification and both performance scenarios.

No HTTP errors or failed checks were observed in either performance retest.
All configured latency and error-rate thresholds were satisfied.