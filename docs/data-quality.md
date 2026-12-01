# Data Quality: Missing and Conflicting Data, Validation Rules

This document explains how Qaryati handles missing and conflicting village data, which validation rules
protect the seven content modules, and what the final review of the real village dataset found.

Related documents: [Village content modules](content-modules.md),
[Security, verification, conflicts and audit](security-and-verification.md),
and the [Real Village Dataset](../README.md#real-village-dataset) section of the README.

## 1. Principles

1. **No information without a source.** Every content record (population, history, events, landmarks,
   heritage, economic activities, facilities) must reference an existing source (`sourceId`).
   The API rejects a record whose source does not exist.
2. **Missing is better than guessed.** If no reliable source gives a value, the record or field is left
   out. We never estimate, interpolate or copy a value from a neighbouring village.
3. **Conflicts are kept, not hidden.** When two reliable sources disagree, both values are stored, each
   with its own source, and the difference is documented and can be reported as a data conflict.
4. **Everything is reviewed.** All imported and newly created records start as `PENDING`. Any update to a
   record sets it back to `PENDING`, so changed information is always reviewed again.

## 2. Missing Data Strategy

| Situation | What we do |
|---|---|
| No source gives the value | Leave the record or optional field out (stored as `NULL`, never as an empty string) |
| A source is unreadable or unreliable for a figure | Skip that figure and note it below; use another source if one exists |
| A figure covers more than one place | Exclude it, because it cannot be split reliably |
| A whole category is missing for a village | Leave it empty; the API returns an empty list, not an error |
| Coordinates for a landmark are unknown | Leave both `latitude` and `longitude` empty (they must be given together) |

Known gaps in the current dataset:

- **Awarta, 1945:** the Village Statistics figure (1,470) covers Awarta and Odala together, so it was excluded.
- **Awarta, 2007:** the ARIJ profile's PDF text is corrupted (for example a total population of 83,835),
  so no 2007 figure was taken from it.
- **Burqa:** only the 2007 census figure is recorded.
- **Jamma'in:** the ARIJ town profile could not be accessed, so clinics and kindergartens are not yet recorded.
- **Landmark coordinates:** not recorded for most landmarks.

## 3. Conflicting Data Strategy

When reliable sources disagree:

1. Store each value as its own record with its own source (for example two population records for the same year).
2. Do not delete or overwrite the older value.
3. Report the disagreement through the data conflicts API (`POST /api/v1/data-conflicts`), so an
   `ADMIN` or `REVIEWER` can review and resolve it.
4. Keep both records `PENDING` until the conflict is resolved.

Known conflicts in the current dataset:

| Village | Field | Values | Sources |
|---|---|---|---|
| Asira ash-Shamaliya | Population 2007 | 7,556 / 7,441 | City Population (PCBS figures) / ARIJ town profile |
| Sebastia | Population 2025 | 3,800 (estimate) vs the census trend (3,205 in 2017) | PCHR field report / PCBS 2017 |
| Asira ash-Shamaliya | Name origin | Grape juice or olive pressing / firewood ("Asiret el Hatab") | Village council / Wikipedia and Palmer (1881) |
| Jamma'in | Distance from Nablus | 11.26 km south / 16 km south-west | Seed data (ARIJ) / Wikipedia |
| Awarta | Distance from Nablus | 6.87 km / about 8 km south-east | Seed data (ARIJ) / Wikipedia |

## 4. Validation Rules

Validation happens in two layers: request validation (Bean Validation) and service checks. All errors use the
unified error format (`timestamp`, `status`, `error`, `message`, `path`, `fieldErrors`).

| Rule | Where | Response |
|---|---|---|
| Required fields (for example `name`) must be present | Request DTO | `400`, field listed in `fieldErrors` |
| `sourceId` must reference an existing source | Service | `400`, `Source not found with id: ...` |
| The village in the URL must exist | `VillageGuard` | `404` |
| A record must belong to the village in the URL | Service (`findByIdAndVillageId`) | `404` |
| `latitude` and `longitude` must be given together | Service, mirrors a database constraint | `400` |
| Type fields must be a known enum value (for example `RELIGIOUS_SITE`, `SCHOOL`, `CENSUS`) | JSON mapping | `400` |
| Optional blank text is stored as `NULL` | Service | n/a |
| Create and update need `ADMIN` or `EDITOR`; delete needs `ADMIN` | `@PreAuthorize` | `401` / `403` |
| Any update resets `verificationStatus` to `PENDING` | `VillageContent.markPendingReview()` | n/a |

## 5. Final Review of the Real Village Dataset

The seed script (`scripts/seed-real-data.sql`) was loaded into a local Docker database and checked against
the collected source data and through the REST API.

Record counts per village after seeding:

| Village | Population | History | Events | Landmarks | Heritage | Economy | Facilities |
|---|---:|---:|---:|---:|---:|---:|---:|
| Asira ash-Shamaliya | 9 | 1 | 10 | 4 | 2 | 5 | 7 |
| Sebastia | 6 | 1 | 8 | 8 | 2 | 3 | 5 |
| Awarta | 4 | 1 | 14 | 5 | 1 | 4 | 10 |
| Burqa | 1 | 1 | 5 | 8 | 3 | 5 | 6 |
| Jamma'in | 8 | 1 | 13 | 8 | 3 | 4 | 5 |

Results:

- All counts match the collected data, except the Awarta landmarks.
- **Awarta landmarks:** the tombs of Phinehas, Eleazar and Ithamar were not seeded because their only source
  was a book that is not about the village. The ARIJ profile does list two of the tombs (al-Uzayr and
  al-Mufaddal), so these two were added through the API with the ARIJ source to check the create flow end to end.
- All seven content endpoints return the seeded records, each linked to its source and `PENDING`.
- Manual API checks on real data:
    - `POST` without credentials returns `401` in the unified error format.
    - `POST` as `ADMIN` returns the new record with status `PENDING`.
    - Each create is written to the audit log with the actor and a full snapshot of the new values.
    - A missing `name` returns `400` with `fieldErrors`.
    - An unknown `sourceId` returns `400` with a clear message.
- Seed data is inserted with SQL, so it bypasses API validation and auditing. This review is the check
  that replaces them for the initial dataset.

## 6. Follow-ups

- Add the two Awarta tombs (al-Uzayr and al-Mufaddal, source: ARIJ Awarta profile) to the seed script.
- The seed updates village coordinates by name only; on a database with an older village of the same name,
  both rows are updated. Matching by governorate too would prevent this.
- Fill the missing figures listed in section 2 when a reliable source is found.