# Qaryati - API Contract Test Results

## 1. Overview

Every operation documented in [`qaryati-openapi.yaml`](qaryati-openapi.yaml) was called against the
running application. For each call:

- the HTTP status code was compared with the documented responses;
- the response body was validated against the documented schema, as Apidog's response validation
  does (types, required fields, nullable fields).

- **Date:** 2026-11-29
- **Application:** Docker build of `feature/shereen-final-performance`, with the real five-village dataset
- **Authentication:** HTTP Basic with the bootstrap `ADMIN` account; anonymous calls for public
  endpoints and for the 401 checks

## 2. Results

| Metric | Result |
|---|---:|
| Documented operations | 66 |
| Operations called | 66 |
| Checks (status and schema) | 75 + 3 manual |
| Passed | 78 |
| Schema mismatches | 0 |

The automated run covered 65 operations. It creates its own test village and leaves it in place.
`DELETE /api/v1/villages/{id}` was then checked separately on that village:

| Request | Expected | Actual |
|---|---|---|
| DELETE as ADMIN while the village still has a name, a nearby place and a data conflict | 409 Conflict | 409, shared error format |
| DELETE without credentials | 401 | 401 |
| DELETE as ADMIN after the related rows were removed | 204 | 204 |
| GET the deleted village | 404 | 404 |

## 3. Findings and Fixes

| Finding | Action |
|---|---|
| `DELETE /villages/{id}` returns 409 when related data exists, but the spec listed only 204, 401 and 404 | `409` added to the spec |
| Geocoding returns 503 when Nominatim fails (new behaviour) | `503` added to the spec |
| `DELETE /villages/{id}` is allowed for any authenticated user, while content deletion requires `ADMIN` | Reported to the Security & Verification owner. Not changed here |
| Village names, nearby places and data conflicts have no DELETE endpoint, so a village cannot be fully removed through the API | Documented in the spec description |

## 4. Apidog

Status: the updated specification still has to be imported into the team's Apidog project, and its
endpoints run there with Basic Auth. This section will be updated with the Apidog results.
