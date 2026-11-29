# ADR-002: Geocoding Resilience and Performance

## Status
Accepted (updated 2026-11-29: governorate matching, bounded cache and error handling)

## Context
The Qaryati application depends on the external Nominatim geocoding service to retrieve village coordinates.

External services may respond slowly, become temporarily unavailable, or receive repeated requests for the same location.

Village names also repeat across governorates: for example, برقة exists in both Nablus and
Ramallah governorates. Nominatim does not return the governorate in the address of Palestinian
villages; it returns only the Oslo area ("منطقة ب") and "West Bank". A name-only search therefore
returned the first match, which could belong to another governorate.

The application needs mechanisms to handle these situations and to reduce unnecessary requests.

## Decision
We decided to implement the following mechanisms:

1. **Connection Timeout (2 s):** Limits the time allowed to establish a connection to Nominatim.
2. **Read Timeout (3 s):** Limits the time allowed to receive a response.
3. **Retry:** Retries once, after 1.1 s, on a connection failure, a timeout or a 5xx response.
   A 429 (Too Many Requests) is **not** retried, because a retry would make the overload worse.
4. **Caching:** Successful results are stored in a Caffeine cache with at most 1,000 entries, each
   kept for 24 hours. Empty results ("not found") are not cached, so a lookup can succeed after
   OpenStreetMap is corrected.
5. **Rate Limiting:** At most one request per second to Nominatim, following its usage policy.
6. **Geographic governorate matching:**
   - The governorate boundary ("محافظة نابلس") is looked up once and kept in memory.
   - The village is searched only inside the governorate's bounding box (`viewbox`, `bounded=1`).
   - A result is accepted only if its point lies inside the governorate polygon.
   - If the governorate cannot be found, no coordinates are returned, because coordinates from another
     governorate would be worse than none.
7. **Error responses:** When Nominatim cannot be reached or returns an error after the retry, the API
   returns `503 Service Unavailable` in the shared error format instead of a generic `500`.

## Consequences

### Positive
- Reduces unnecessary external API calls.
- Improves response time for repeated requests.
- Handles temporary connection failures.
- Reduces the risk of exceeding the provider's usage limits.
- A village with the same name in another governorate is never returned.
- Memory use of the cache is bounded, and old results expire.

### Negative
- Adds configuration and implementation complexity.
- Cached results may stay outdated for up to 24 hours.
- Retries may increase response time when the external service is unavailable.
- The first lookup in each governorate needs one extra Nominatim request, about 1 s because of the
  rate limiter.
- Two villages with the same name inside the same governorate cannot be told apart; the first match
  is returned. These cases still need manual checking.
- The boundary is simplified to about 50 m, so a village exactly on a governorate border may be
  rejected. This was not observed for the five dataset villages.

## Alternatives Considered
- Sending every request directly to Nominatim without caching or rate limiting.
- Retrying requests repeatedly without a retry limit.
- Matching the governorate by text in the address: not possible, because Nominatim does not return
  the governorate for these villages.
- Adding the governorate name to the search text: "برقة نابلس" and "سبسطية نابلس" both returned
  no results in a check on 2026-11-29.

These alternatives were rejected because they could increase external requests, return wrong
locations, or negatively affect reliability.

## References
- https://operations.osmfoundation.org/policies/nominatim/
- https://nominatim.org/release-docs/latest/api/Search/
