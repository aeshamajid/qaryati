# Village Search and Listing Test Results

Script: [village-search-test.js](village-search-test.js)
Raw summary: [results/village-search.json](results/village-search.json)

## Scenario

The most common user action: browsing and searching villages. Public endpoints, no authentication.
Each iteration sends three requests, then waits 1 second (think time):

1. `GET /api/v1/villages?page=0&size=10`: first page of the village list
2. `GET /api/v1/villages?search=<term>&page=0&size=10&sortBy=...&direction=...`: search by name with a
   random sort (`nameEn` ascending or descending, `createdAt` descending). Terms come from the real dataset,
   including partial terms (`sha`, `a`) and one term with no match.
3. `GET /api/v1/villages?status=PENDING&page=0&size=5`: filter by verification status

## Conditions

- Date: 2026-12-01, on the integrated `develop` code (all team changes merged)
- Local Docker setup (application and PostgreSQL containers), real dataset of five villages loaded
- k6 v2.4.0
- Load: ramp up to 5 virtual users over 30 s, hold 1 min, ramp down over 30 s (2 min in total)
- Thresholds: p(95) < 500 ms, error rate < 1%

## Results

| Metric | Value |
|---|---:|
| Requests | 1,344 |
| Iterations | 448 |
| Average response time | 14.21 ms |
| Median | 12.35 ms |
| p(90) | 22.28 ms |
| p(95) | 27.76 ms |
| Max | 75.87 ms |
| Throughput | 11.17 requests/s |
| Error rate | 0.00% (0 of 1,344) |
| Checks passed | 100% (2,240 of 2,240) |

Both thresholds passed.

## Notes

- Throughput is limited by the 1-second think time in each iteration, which models a real user, not by the
  server. The response times show the server has a large margin under this load.
- The dataset is small (five villages). Pagination keeps every response to at most 10 records, so response
  size stays constant as data grows. A larger dataset would be needed to measure the effect of the name
  search on response time.