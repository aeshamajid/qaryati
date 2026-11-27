package com.qaryati.content;

import com.qaryati.economy.EconomicActivityController;
import com.qaryati.economy.EconomicActivityService;
import com.qaryati.event.HistoricalEventController;
import com.qaryati.event.HistoricalEventResponse;
import com.qaryati.event.HistoricalEventService;
import com.qaryati.facility.FacilityController;
import com.qaryati.facility.FacilityService;
import com.qaryati.heritage.CulturalHeritageController;
import com.qaryati.heritage.CulturalHeritageService;
import com.qaryati.history.VillageHistoryController;
import com.qaryati.history.VillageHistoryResponse;
import com.qaryati.history.VillageHistoryService;
import com.qaryati.landmark.LandmarkController;
import com.qaryati.landmark.LandmarkService;
import com.qaryati.landmark.LandmarkType;
import com.qaryati.population.PopulationRecordController;
import com.qaryati.population.PopulationRecordResponse;
import com.qaryati.population.PopulationRecordService;
import com.qaryati.population.RecordType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web-layer tests for the content controllers: request validation, HTTP status codes,
 * and query-parameter binding. Services are mocked and security is not involved,
 * so only the controller contract is tested here.
 */
@ExtendWith(MockitoExtension.class)
class ContentControllerTest {

    @Mock private PopulationRecordService populationService;
    @Mock private VillageHistoryService historyService;
    @Mock private HistoricalEventService eventService;
    @Mock private LandmarkService landmarkService;
    @Mock private CulturalHeritageService heritageService;
    @Mock private EconomicActivityService economyService;
    @Mock private FacilityService facilityService;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(
                new PopulationRecordController(populationService),
                new VillageHistoryController(historyService),
                new HistoricalEventController(eventService),
                new LandmarkController(landmarkService),
                new CulturalHeritageController(heritageService),
                new EconomicActivityController(economyService),
                new FacilityController(facilityService)
        ).build();
    }

    // ---------- population ----------

    @Test
    void population_validPost_returns201() throws Exception {
        when(populationService.create(eq(1L), any())).thenReturn(new PopulationRecordResponse(
                10L, 1L, 2017, 3500, RecordType.CENSUS, 5L, "PCBS", VerificationStatus.PENDING));

        mvc.perform(post("/api/v1/villages/1/population-records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"referenceYear": 2017, "populationCount": 3500, "recordType": "CENSUS", "sourceId": 5}
                                """))
                .andExpect(status().isCreated());
    }

    @Test
    void population_postWithMissingFields_returns400AndSkipsService() throws Exception {
        mvc.perform(post("/api/v1/villages/1/population-records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(populationService);
    }

    @Test
    void population_postWithNegativeCount_returns400() throws Exception {
        mvc.perform(post("/api/v1/villages/1/population-records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"referenceYear": 2017, "populationCount": -5, "recordType": "CENSUS", "sourceId": 5}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(populationService);
    }

    @Test
    void population_postWithUnknownRecordType_returns400() throws Exception {
        mvc.perform(post("/api/v1/villages/1/population-records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"referenceYear": 2017, "populationCount": 3500, "recordType": "GUESS", "sourceId": 5}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(populationService);
    }

    @Test
    void population_delete_returns204() throws Exception {
        mvc.perform(delete("/api/v1/villages/1/population-records/10"))
                .andExpect(status().isNoContent());

        verify(populationService).delete(1L, 10L);
    }

    @Test
    void population_getForMissingVillage_returns404() throws Exception {
        when(populationService.getHistory(99L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Village not found with id: 99"));

        mvc.perform(get("/api/v1/villages/99/population-records"))
                .andExpect(status().isNotFound());
    }

    // ---------- history ----------

    @Test
    void history_putNewOverview_returns201() throws Exception {
        when(historyService.upsert(eq(1L), any()))
                .thenReturn(new VillageHistoryService.UpsertResult(historyResponse(), true));

        mvc.perform(put("/api/v1/villages/1/history")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"overview": "An old village.", "sourceId": 5}
                                """))
                .andExpect(status().isCreated());
    }

    @Test
    void history_putExistingOverview_returns200() throws Exception {
        when(historyService.upsert(eq(1L), any()))
                .thenReturn(new VillageHistoryService.UpsertResult(historyResponse(), false));

        mvc.perform(put("/api/v1/villages/1/history")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"overview": "An old village.", "sourceId": 5}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void history_putBlankOverview_returns400() throws Exception {
        mvc.perform(put("/api/v1/villages/1/history")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"overview": "   ", "sourceId": 5}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(historyService);
    }

    // ---------- events ----------

    @Test
    void events_postWithoutYear_returns201() throws Exception {
        when(eventService.create(eq(1L), any())).thenReturn(new HistoricalEventResponse(
                20L, 1L, "Old mill built", "Date unknown.", null, 5L, "Archive", VerificationStatus.PENDING));

        mvc.perform(post("/api/v1/villages/1/historical-events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Old mill built", "description": "Date unknown.", "sourceId": 5}
                                """))
                .andExpect(status().isCreated());
    }

    @Test
    void events_postWithTooLongTitle_returns400() throws Exception {
        String longTitle = "a".repeat(201);

        mvc.perform(post("/api/v1/villages/1/historical-events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "%s", "description": "Text.", "eventYear": 1950, "sourceId": 5}
                                """.formatted(longTitle)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(eventService);
    }

    // ---------- landmarks ----------

    @Test
    void landmarks_postWithLatitudeOutOfRange_returns400() throws Exception {
        mvc.perform(post("/api/v1/villages/1/landmarks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Spring", "landmarkType": "SPRING", "latitude": 91.0, "longitude": 35.0, "sourceId": 5}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(landmarkService);
    }

    @Test
    void landmarks_postWithTooManyDecimals_returns400() throws Exception {
        mvc.perform(post("/api/v1/villages/1/landmarks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Spring", "landmarkType": "SPRING", "latitude": 32.1234567, "longitude": 35.0, "sourceId": 5}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(landmarkService);
    }

    @Test
    void landmarks_getWithType_passesTypeToService() throws Exception {
        when(landmarkService.list(1L, LandmarkType.SPRING)).thenReturn(List.of());

        mvc.perform(get("/api/v1/villages/1/landmarks").param("type", "SPRING"))
                .andExpect(status().isOk());

        verify(landmarkService).list(1L, LandmarkType.SPRING);
    }

    @Test
    void landmarks_getWithUnknownType_returns400() throws Exception {
        mvc.perform(get("/api/v1/villages/1/landmarks").param("type", "CASTLE"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(landmarkService);
    }

    // ---------- heritage, economy, facilities ----------

    @Test
    void heritage_postWithoutType_returns400() throws Exception {
        mvc.perform(post("/api/v1/villages/1/cultural-heritage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Embroidery", "sourceId": 5}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(heritageService);
    }

    @Test
    void economy_postWithTooLongName_returns400() throws Exception {
        String longName = "a".repeat(151);

        mvc.perform(post("/api/v1/villages/1/economic-activities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "%s", "activityType": "CROP", "sourceId": 5}
                                """.formatted(longName)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(economyService);
    }

    @Test
    void facilities_delete_returns204() throws Exception {
        mvc.perform(delete("/api/v1/villages/1/facilities/60"))
                .andExpect(status().isNoContent());

        verify(facilityService).delete(1L, 60L);
    }

    // ---------- helpers ----------

    private VillageHistoryResponse historyResponse() {
        return new VillageHistoryResponse(1L, 1L, "An old village.", 5L, "Encyclopedia",
                VerificationStatus.PENDING, null);
    }
}