# ADR-002: Geocoding Resilience and Performance

## Status
Accepted

## Context
The Qaryati application depends on the external Nominatim geocoding service to retrieve village coordinates.

External services may respond slowly, become temporarily unavailable, or receive repeated requests for the same location.

The application needs mechanisms to handle these situations and reduce unnecessary requests.

## Decision
We decided to implement the following mechanisms:

1. **Connection Timeout:** Limits the time allowed to establish a connection to Nominatim.
2. **Read Timeout:** Limits the time allowed to receive a response.
3. **Retry:** Retries a request once when a temporary connection failure occurs.
4. **Caching:** Stores previously retrieved geocoding results to avoid repeated external requests.
5. **Rate Limiting:** Controls request frequency to respect Nominatim's usage policy.

## Consequences

### Positive
- Reduces unnecessary external API calls.
- Improves response time for repeated requests.
- Handles temporary connection failures.
- Reduces the risk of exceeding the provider's usage limits.

### Negative
- Adds configuration and implementation complexity.
- Cached results may become outdated.
- Retries may increase response time when the external service is unavailable.

## Alternatives Considered
- Sending every request directly to Nominatim without caching or rate limiting.
- Retrying requests repeatedly without a retry limit.

These alternatives were rejected because they could increase external requests and negatively affect reliability.

## References
- https://operations.osmfoundation.org/policies/nominatim/