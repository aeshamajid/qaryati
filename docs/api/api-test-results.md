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

On 2026-11-30 the updated specification was imported into the team's Apidog project:

- All 66 endpoints were imported into the existing module, with endpoints, docs, schemas and
  components set to "Overwrite".
- The security scheme was imported: endpoints with `basicAuth` use HTTP Basic, and public endpoints
  inherit "No authentication".
- Credentials are read from the environment variables `basicAuthUsername` and `basicAuthPassword`.
  They are stored only as **Local Values** in the `Local` environment (`http://localhost:8081`),
  so they are not shared with the team workspace.

Requests run in Apidog with response validation enabled:

| Request | Auth | Status | Validation | Result |
|---|---|---:|---|---|
| `GET /api/v1/villages` | none | 200 | Passed | Paged list with the real dataset |
| `GET /api/v1/geocoding?villageName=برقة&governorateName=نابلس` | Basic (ADMIN) | 200 | Passed | 32.2988882, 35.1952164 (Burqa, Nablus) |
| `GET /api/v1/geocoding?villageName=برقة&governorateName=رام الله والبيرة` | Basic (ADMIN) | 200 | Passed | 31.8952589, 35.2532469 (Burqa, Ramallah) |
| `GET /api/v1/geocoding` before the credentials were set | missing | 401 | - | Shared error format: "Authentication is required to access this resource" |

The two geocoding requests return different villages for the same name. This confirms the
governorate matching through Apidog as well. The Ramallah lookup had already been made earlier, so it was served from the cache in 39 ms.
