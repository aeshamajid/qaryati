-- Development seed data for manually testing the village content endpoints
-- (population, history, events, landmarks, heritage, economic activities, facilities).
-- This is NOT a Flyway migration: run it by hand on a local database only.
-- Safe to run more than once.

INSERT INTO governorates (name_ar, name_en)
VALUES ('Nablus', 'Nablus')
    ON CONFLICT (name_ar) DO NOTHING;

INSERT INTO sources (title, publisher, source_type)
SELECT 'Population, Housing and Establishments Census 2017',
       'Palestinian Central Bureau of Statistics',
       'GOVERNMENT_REPORT'
    WHERE NOT EXISTS (
    SELECT 1 FROM sources WHERE title = 'Population, Housing and Establishments Census 2017'
);

INSERT INTO villages (governorate_id, name_ar, name_en)
SELECT g.id, 'Sebastia', 'Sebastia'
FROM governorates g
WHERE g.name_ar = 'Nablus'
  AND NOT EXISTS (SELECT 1 FROM villages WHERE name_en = 'Sebastia');

-- Show the ids to use in Postman requests
SELECT v.id AS village_id, v.name_en, s.id AS source_id, s.title
FROM villages v
         CROSS JOIN sources s
WHERE v.name_en = 'Sebastia'
  AND s.title = 'Population, Housing and Establishments Census 2017';