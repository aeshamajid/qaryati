package com.qaryati.content;

import com.qaryati.economy.ActivityType;
import com.qaryati.economy.EconomicActivityRequest;
import com.qaryati.economy.EconomicActivityResponse;
import com.qaryati.economy.EconomicActivityService;
import com.qaryati.event.HistoricalEventRequest;
import com.qaryati.event.HistoricalEventResponse;
import com.qaryati.event.HistoricalEventService;
import com.qaryati.facility.FacilityRequest;
import com.qaryati.facility.FacilityResponse;
import com.qaryati.facility.FacilityService;
import com.qaryati.facility.FacilityType;
import com.qaryati.heritage.CulturalHeritageRequest;
import com.qaryati.heritage.CulturalHeritageResponse;
import com.qaryati.heritage.CulturalHeritageService;
import com.qaryati.heritage.HeritageType;
import com.qaryati.history.VillageHistory;
import com.qaryati.history.VillageHistoryRepository;
import com.qaryati.history.VillageHistoryRequest;
import com.qaryati.history.VillageHistoryService;
import com.qaryati.landmark.*;
import com.qaryati.population.*;
import com.qaryati.source.Source;
import com.qaryati.source.SourceRepository;
import jakarta.persistence.EntityManager;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

/**
 * Integration tests against the real PostgreSQL schema (all Flyway migrations applied).
 * Each test seeds its own governorate, source and village; the surrounding transaction
 * is rolled back afterwards, so the database is left unchanged.
 */
@SpringBootTest
@Transactional
class VillageContentIntegrationTest {

    private static final String SOURCE_TITLE = "Integration Test Source";

    @Autowired private JdbcClient jdbc;
    @Autowired private EntityManager entityManager;
    @Autowired private SourceRepository sourceRepository;
    @Autowired private VillageGuard villageGuard;

    @Autowired private PopulationRecordService populationService;
    @Autowired private PopulationRecordRepository populationRepository;
    @Autowired private VillageHistoryService historyService;
    @Autowired private VillageHistoryRepository historyRepository;
    @Autowired private HistoricalEventService eventService;
    @Autowired private LandmarkService landmarkService;
    @Autowired private LandmarkRepository landmarkRepository;
    @Autowired private CulturalHeritageService heritageService;
    @Autowired private EconomicActivityService economyService;
    @Autowired private FacilityService facilityService;

    private Long villageId;
    private Long sourceId;

    @BeforeEach
    void seedVillageAndSource() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        Long governorateId = jdbc.sql("INSERT INTO governorates (name_ar) VALUES (:name) RETURNING id")
                .param("name", "Test Governorate " + suffix)
                .query(Long.class).single();

        sourceId = jdbc.sql("INSERT INTO sources (title, source_type) VALUES (:title, 'BOOK') RETURNING id")
                .param("title", SOURCE_TITLE)
                .query(Long.class).single();

        villageId = jdbc.sql("INSERT INTO villages (governorate_id, name_ar) VALUES (:gov, :name) RETURNING id")
                .param("gov", governorateId)
                .param("name", "Test Village " + suffix)
                .query(Long.class).single();
    }

    // ---------- village check ----------

    @Test
    void villageGuard_acceptsExistingVillageAndRejectsMissingOne() {
        assertThatCode(() -> villageGuard.requireExists(villageId)).doesNotThrowAnyException();
        assertStatus(() -> villageGuard.requireExists(-1L), HttpStatus.NOT_FOUND);
    }

    // ---------- population ----------

    @Test
    void population_historyIsOrderedByYearAndLoadsSource() {
        populationService.create(villageId, new PopulationRecordRequest(2017, 3500, RecordType.CENSUS, sourceId));
        populationService.create(villageId, new PopulationRecordRequest(1997, 2100, RecordType.CENSUS, sourceId));

        List<PopulationRecordResponse> history = populationService.getHistory(villageId);

        assertThat(history).extracting(PopulationRecordResponse::referenceYear).containsExactly(1997, 2017);
        assertThat(history).allSatisfy(r -> assertThat(r.sourceTitle()).isEqualTo(SOURCE_TITLE));
    }

    @Test
    void population_duplicateThroughServiceReturns409() {
        PopulationRecordRequest request = new PopulationRecordRequest(2017, 3500, RecordType.CENSUS, sourceId);
        populationService.create(villageId, request);

        assertStatus(() -> populationService.create(villageId, request), HttpStatus.CONFLICT);
    }

    @Test
    void population_databaseUniqueConstraintRejectsDuplicateEvenWithoutServiceCheck() {
        Source source = sourceRepository.findById(sourceId).orElseThrow();
        populationRepository.saveAndFlush(populationRecord(source));

        assertThatThrownBy(() -> populationRepository.saveAndFlush(populationRecord(source)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void population_updateResetsVerifiedRecordToPending() {
        Long id = populationService.create(villageId,
                new PopulationRecordRequest(2017, 3500, RecordType.CENSUS, sourceId)).id();

        // Simulate a reviewer approving the record, then reload from the database
        jdbc.sql("UPDATE population_records SET verification_status = 'VERIFIED' WHERE id = :id")
                .param("id", id).update();
        entityManager.clear();
        assertThat(populationService.getById(villageId, id).verificationStatus())
                .isEqualTo(VerificationStatus.VERIFIED);

        PopulationRecordResponse updated = populationService.update(villageId, id,
                new PopulationRecordRequest(2017, 3600, RecordType.CENSUS, sourceId));

        assertThat(updated.populationCount()).isEqualTo(3600);
        assertThat(updated.verificationStatus()).isEqualTo(VerificationStatus.PENDING);
    }

    @Test
    void population_deleteRemovesRecord() {
        Long id = populationService.create(villageId,
                new PopulationRecordRequest(2017, 3500, RecordType.CENSUS, sourceId)).id();

        populationService.delete(villageId, id);

        assertThat(populationService.getHistory(villageId)).isEmpty();
    }

    // ---------- history ----------

    @Test
    void history_upsertCreatesOnceThenReplacesSameRow() {
        VillageHistoryService.UpsertResult first =
                historyService.upsert(villageId, new VillageHistoryRequest("First overview.", sourceId));
        VillageHistoryService.UpsertResult second =
                historyService.upsert(villageId, new VillageHistoryRequest("Second overview.", sourceId));

        assertThat(first.created()).isTrue();
        assertThat(second.created()).isFalse();
        assertThat(second.history().id()).isEqualTo(first.history().id());
        assertThat(second.history().updatedAt()).isNotNull();
        assertThat(historyService.get(villageId).overview()).isEqualTo("Second overview.");
    }

    @Test
    void history_databaseAllowsOnlyOneOverviewPerVillage() {
        Source source = sourceRepository.findById(sourceId).orElseThrow();
        historyRepository.saveAndFlush(history(source, "First."));

        assertThatThrownBy(() -> historyRepository.saveAndFlush(history(source, "Second.")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // ---------- events ----------

    @Test
    void events_timelinePutsBceFirstAndUndatedLast() {
        eventService.create(villageId, new HistoricalEventRequest("School opened", "First school.", 1952, sourceId));
        eventService.create(villageId, new HistoricalEventRequest("Old mill built", "Date unknown.", null, sourceId));
        eventService.create(villageId, new HistoricalEventRequest("Canaanite settlement", "Earliest traces.", -1500, sourceId));

        assertThat(eventService.getTimeline(villageId))
                .extracting(HistoricalEventResponse::eventYear)
                .containsExactly(-1500, 1952, null);
    }

    // ---------- landmarks ----------

    @Test
    void landmarks_filterByTypeAndKeepExactCoordinates() {
        landmarkService.create(villageId, new LandmarkRequest("Ein Al-Balad", LandmarkType.SPRING, null,
                new BigDecimal("32.221100"), new BigDecimal("35.254400"), sourceId));
        landmarkService.create(villageId, new LandmarkRequest("Old Mosque", LandmarkType.RELIGIOUS_SITE, null,
                null, null, sourceId));

        List<LandmarkResponse> springs = landmarkService.list(villageId, LandmarkType.SPRING);

        assertThat(springs).extracting(LandmarkResponse::name).containsExactly("Ein Al-Balad");
        assertThat(springs.get(0).latitude()).isEqualByComparingTo("32.2211");
        assertThat(landmarkService.list(villageId, null)).hasSize(2);
    }

    @Test
    void landmarks_databaseRejectsLatitudeWithoutLongitude() {
        Landmark landmark = new Landmark();
        landmark.setVillageId(villageId);
        landmark.setName("Broken coordinates");
        landmark.setLandmarkType(LandmarkType.OTHER);
        landmark.setSource(sourceRepository.findById(sourceId).orElseThrow());
        landmark.setLatitude(new BigDecimal("32.221100"));

        assertThatThrownBy(() -> landmarkRepository.saveAndFlush(landmark))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // ---------- heritage, economy, facilities ----------

    @Test
    void heritage_filtersByTypeAndStoresBlankDescriptionAsNull() {
        heritageService.create(villageId, new CulturalHeritageRequest("Embroidery", HeritageType.TRADITIONAL_CRAFT, "  ", sourceId));
        heritageService.create(villageId, new CulturalHeritageRequest("Musakhan", HeritageType.TRADITIONAL_FOOD, null, sourceId));

        assertThat(heritageService.list(villageId, HeritageType.TRADITIONAL_FOOD))
                .extracting(CulturalHeritageResponse::name).containsExactly("Musakhan");
        assertThat(heritageService.list(villageId, HeritageType.TRADITIONAL_CRAFT).get(0).description()).isNull();
    }

    @Test
    void economy_filtersByType() {
        economyService.create(villageId, new EconomicActivityRequest("Olives", ActivityType.CROP, null, sourceId));
        economyService.create(villageId, new EconomicActivityRequest("Pottery", ActivityType.CRAFT, null, sourceId));

        assertThat(economyService.list(villageId, ActivityType.CROP))
                .extracting(EconomicActivityResponse::name).containsExactly("Olives");
    }

    @Test
    void facilities_filterByType() {
        facilityService.create(villageId, new FacilityRequest("Boys School", FacilityType.SCHOOL, null, sourceId));
        facilityService.create(villageId, new FacilityRequest("Health Clinic", FacilityType.CLINIC, null, sourceId));

        assertThat(facilityService.list(villageId, FacilityType.SCHOOL))
                .extracting(FacilityResponse::name).containsExactly("Boys School");
    }

    // ---------- helpers ----------

    private PopulationRecord populationRecord(Source source) {
        PopulationRecord record = new PopulationRecord();
        record.setVillageId(villageId);
        record.setReferenceYear(2017);
        record.setPopulationCount(3500);
        record.setRecordType(RecordType.CENSUS);
        record.setSource(source);
        return record;
    }

    private VillageHistory history(Source source, String overview) {
        VillageHistory history = new VillageHistory();
        history.setVillageId(villageId);
        history.setOverview(overview);
        history.setSource(source);
        return history;
    }

    private void assertStatus(ThrowingCallable call, HttpStatus expected) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode()).isEqualTo(expected));
    }
}