# ADR-001: Geocoding Provider Abstraction

## Status
Accepted

## Context
Qaryati needs to retrieve geographic coordinates (latitude and longitude) for Palestinian villages using their names.

The application should support geocoding without depending directly on a specific external service. It should also allow replacing the current provider in the future without changing the business logic.

## Decision
We decided to use **Nominatim (OpenStreetMap)** as the initial geocoding provider.

We introduced a `GeocodingProvider` interface to separate the geocoding logic from the external service implementation.

The `NominatimGeocodingProvider` class implements this interface and communicates with the Nominatim API.

The implementation also includes:
- Connection and read timeouts.
- Retry handling for temporary connection failures.
- Caching to reduce repeated external requests.
- Rate limiting to respect the provider's usage policy.

## Consequences

### Positive
- The application is not tightly coupled to Nominatim.
- Another geocoding provider can be added in the future.
- Caching reduces unnecessary API calls.
- Timeouts and retry handling improve resilience.

### Negative
- The application depends on an external service.
- Nominatim's usage policy and rate limits must be respected.
- Geocoding results may not always be available or accurate.

## Alternatives Considered
- Implementing geocoding manually: rejected because it requires maintaining geographic data.
- Integrating a different geocoding provider: not selected for the initial implementation.

## References
- https://nominatim.org/
- https://operations.osmfoundation.org/policies/nominatim/