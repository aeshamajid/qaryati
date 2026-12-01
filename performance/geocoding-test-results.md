# Qaryati - Geocoding API Test Results

## 1. Test Overview

The Geocoding API was tested against the real Nominatim service to verify that the application
returns the coordinates of the right village, including villages that share a name with a village
in another governorate.

- **Method:** GET
- **Endpoint:** `/api/v1/geocoding?villageName=...&governorateName=...`
- **Authentication:** Basic Auth with an `ADMIN` or `EDITOR` account. Anonymous requests return 401,
  and other roles return 403.
- **Date:** 2026-11-29, on the application built from `feature/shereen-final-performance` in Docker.

## 2. Results

| Village | Governorate | Status | Latitude, Longitude | Time | Note |
|---|---|---:|---|---:|---|
| برقة | نابلس | 200 | 32.2988882, 35.1952164 | 1.30 s | First lookup in Nablus: also loads the governorate boundary |
| سبسطية | نابلس | 200 | 32.2758129, 35.1952115 | 0.97 s | |
| عورتا | نابلس | 200 | 32.1616248, 35.2857681 | 1.02 s | |
| جماعين | نابلس | 200 | 32.1317415, 35.2021585 | 0.92 s | |
| عصيرة الشمالية | نابلس | 404 | - | 1.18 s | OpenStreetMap has only a road with this name, not the village |
| بيتا | نابلس | 200 | 32.1422720, 35.2856583 | 0.89 s | |
| برقة | رام الله والبيرة | 200 | 31.8952589, 35.2532469 | 2.40 s | **Same name, other governorate:** the Ramallah village is returned |
| برقة | نابلس (repeated) | 200 | 32.2988882, 35.1952164 | 0.01 s | Served from the cache |
| برقة | Nablus | 200 | 32.2988882, 35.1952164 | 1.46 s | English governorate name |

Response times include the one-request-per-second rate limiter.

## 3. Same-Name Villages

Nominatim returns two villages for "برقة": one in Nablus governorate and one in Ramallah governorate.
The address of both contains only "منطقة ب" and "الضفة الغربية", with no governorate.

- **Before this change:** the governorate parameter was used only in the cache key. Both
  `برقة / نابلس` and `برقة / رام الله والبيرة` returned the first result, the Nablus village.
- **After this change:** the result must lie inside the governorate boundary from OpenStreetMap, so
  each request returns the village of the requested governorate. See
  [ADR-002](../docs/adr/ADR-002-geocoding-resilience.md).

## 4. Error Handling

| Situation | Response |
|---|---|
| Missing or blank parameter | 400 |
| No settlement with this name inside the governorate | 404 `Location not found` |
| Governorate not found in OpenStreetMap | 404 `Location not found` |
| Nominatim timeout, connection failure or 5xx (after one retry) | 503 `Geocoding service is temporarily unavailable` |
| Nominatim 429 Too Many Requests (not retried) | 503 |

All errors use the shared JSON error format.

## 5. Automated Tests

Nominatim is replaced by fake responses (`MockRestServiceServer`), so the tests never call the internet:

- `NominatimGeocodingProviderTest`:
  - a same-name village in another governorate is skipped or not returned;
  - non-settlement results (roads) are ignored;
  - the governorate boundary is looked up only once;
  - an unknown governorate is handled;
  - a city result is never used as the governorate boundary.
- `GovernorateAreaTest`: point-in-polygon checks, including holes, an L-shaped boundary, MultiPolygon
  and the bounding-box fallback.
- `NominatimResilienceTest`, which uses the real Spring cache and retry proxies:
  - a repeated lookup is served from the cache, and "not found" is not cached;
  - a timeout is retried once, and a 5xx is retried once and then reported;
  - a 429 is not retried;
  - the read timeout stops waiting for a server that never answers.
- `GeocodingSecurityIntegrationTest`: roles, 400 and 404, and 503 for a provider timeout and for a rate limit.
