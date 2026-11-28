# ADR-003: Performance Testing with k6

## Status
Accepted

## Context
The Qaryati backend provides REST API endpoints that must remain responsive when multiple users access the application simultaneously.

Functional tests verify that endpoints work correctly, but they do not measure how the application performs under concurrent requests.

Therefore, a performance testing tool is needed to evaluate response times, request failures, and system behavior under load.

## Decision
We decided to use **k6** for performance testing.

k6 scripts are written in JavaScript and allow us to simulate multiple virtual users sending requests to the Qaryati API.

The tests measure:
- Average response time.
- 90th and 95th percentile response times.
- Request failure rate.
- Number of requests and iterations.

We also define thresholds to identify performance problems.

## Consequences

### Positive
- Supports load testing with virtual users.
- Provides useful performance metrics.
- Allows reusable JavaScript test scripts.
- Supports automated performance thresholds.

### Negative
- Requires writing and maintaining test scripts.
- Test results depend on the testing environment and available resources.
- Load tests may consume significant system resources.

## Alternatives Considered
- Manual testing using Apidog: useful for functional API testing but less suitable for repeatable load testing.
- Apache JMeter: a capable performance testing tool, but k6 was selected for its JavaScript-based scripting and lightweight execution.

## References
- https://grafana.com/docs/k6/latest/