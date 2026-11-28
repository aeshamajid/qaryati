-- Prevent duplicate population records for the same village, year, type and source.
-- Enforced in the database so concurrent requests cannot bypass the service check.
ALTER TABLE population_records
    ADD CONSTRAINT uq_population_village_year_type_source
        UNIQUE (village_id, reference_year, record_type, source_id);

-- PostgreSQL does not index foreign keys automatically,
-- and every content endpoint filters by village_id.
CREATE INDEX idx_historical_events_village_year ON historical_events (village_id, event_year);
CREATE INDEX idx_landmarks_village_id           ON landmarks (village_id);
CREATE INDEX idx_cultural_heritage_village_id   ON cultural_heritage (village_id);
CREATE INDEX idx_economic_activities_village_id ON economic_activities (village_id);
CREATE INDEX idx_facilities_village_id          ON facilities (village_id);