package com.qaryati.verification;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for reviewing village content records (population, history,
 * heritage, economic activities, facilities): a review decision must update the
 * reviewed record's verification status in the database.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ContentVerificationIntegrationTest {

    private static final String REVIEWER = "reviewer.test@example.com";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbc;

    private Long governorateId;
    private Long villageId;
    private Long sourceId;

    @BeforeEach
    void seedTestData() {
        governorateId = jdbc.sql("INSERT INTO governorates (name_ar) VALUES (:name) RETURNING id")
                .param("name", "Test Governorate " + shortId())
                .query(Long.class).single();

        sourceId = jdbc.sql("INSERT INTO sources (title, source_type) VALUES ('Test Source', 'BOOK') RETURNING id")
                .query(Long.class).single();

        villageId = createVillage();

        jdbc.sql("""
                INSERT INTO users (full_name, email, password_hash, role)
                VALUES ('Test Reviewer', :email, 'not-used-in-tests', 'REVIEWER')
                ON CONFLICT (email) DO NOTHING
                """)
                .param("email", REVIEWER)
                .update();
    }

    @Test
    @WithMockUser(username = REVIEWER, roles = "REVIEWER")
    void approvingPopulationRecordMarksItVerified() throws Exception {
        Long recordId = jdbc.sql("""
                INSERT INTO population_records (village_id, reference_year, population_count, record_type, source_id)
                VALUES (:village, 2017, 3500, 'CENSUS', :source) RETURNING id
                """)
                .param("village", villageId)
                .param("source", sourceId)
                .query(Long.class).single();

        submitReview("POPULATION_RECORD", recordId, villageId, "APPROVED")
                .andExpect(status().isCreated());

        assertThat(statusOf("population_records", recordId)).isEqualTo("VERIFIED");
    }

    @Test
    @WithMockUser(username = REVIEWER, roles = "REVIEWER")
    void rejectingFacilityMarksItRejected() throws Exception {
        Long recordId = jdbc.sql("""
                INSERT INTO facilities (village_id, name, facility_type, source_id)
                VALUES (:village, 'Boys School', 'SCHOOL', :source) RETURNING id
                """)
                .param("village", villageId)
                .param("source", sourceId)
                .query(Long.class).single();

        submitReview("FACILITY", recordId, villageId, "REJECTED")
                .andExpect(status().isCreated());

        assertThat(statusOf("facilities", recordId)).isEqualTo("REJECTED");
    }

    @Test
    @WithMockUser(username = REVIEWER, roles = "REVIEWER")
    void needsChangesOnVerifiedHistorySendsItBackToPending() throws Exception {
        Long recordId = jdbc.sql("""
                INSERT INTO village_history (village_id, overview, source_id, verification_status)
                VALUES (:village, 'An old village.', :source, 'VERIFIED') RETURNING id
                """)
                .param("village", villageId)
                .param("source", sourceId)
                .query(Long.class).single();

        submitReview("VILLAGE_HISTORY", recordId, villageId, "NEEDS_CHANGES")
                .andExpect(status().isCreated());

        assertThat(statusOf("village_history", recordId)).isEqualTo("PENDING");
    }

    @Test
    @WithMockUser(username = REVIEWER, roles = "REVIEWER")
    void approvingEconomicActivityMarksItVerified() throws Exception {
        Long recordId = jdbc.sql("""
                INSERT INTO economic_activities (village_id, name, activity_type, source_id)
                VALUES (:village, 'Olives', 'CROP', :source) RETURNING id
                """)
                .param("village", villageId)
                .param("source", sourceId)
                .query(Long.class).single();

        submitReview("ECONOMIC_ACTIVITY", recordId, villageId, "APPROVED")
                .andExpect(status().isCreated());

        assertThat(statusOf("economic_activities", recordId)).isEqualTo("VERIFIED");
    }

    @Test
    @WithMockUser(username = REVIEWER, roles = "REVIEWER")
    void reviewingRecordFromAnotherVillageReturns400() throws Exception {
        Long otherVillageId = createVillage();
        Long recordId = jdbc.sql("""
                INSERT INTO cultural_heritage (village_id, name, heritage_type, source_id)
                VALUES (:village, 'Embroidery', 'TRADITIONAL_CRAFT', :source) RETURNING id
                """)
                .param("village", otherVillageId)
                .param("source", sourceId)
                .query(Long.class).single();

        submitReview("CULTURAL_HERITAGE", recordId, villageId, "APPROVED")
                .andExpect(status().isBadRequest());

        assertThat(statusOf("cultural_heritage", recordId)).isEqualTo("PENDING");
    }

    // ---------- helpers ----------

    private org.springframework.test.web.servlet.ResultActions submitReview(
            String recordType, Long recordId, Long reviewVillageId, String decision) throws Exception {

        return mockMvc.perform(post("/api/v1/verification-reviews")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "villageId": %d,
                            "recordType": "%s",
                            "recordId": %d,
                            "decision": "%s",
                            "reviewNote": "Integration test review"
                        }
                        """.formatted(reviewVillageId, recordType, recordId, decision)));
    }

    private Long createVillage() {
        return jdbc.sql("INSERT INTO villages (governorate_id, name_ar) VALUES (:gov, :name) RETURNING id")
                .param("gov", governorateId)
                .param("name", "Test Village " + shortId())
                .query(Long.class).single();
    }

    private String statusOf(String table, Long id) {
        return jdbc.sql("SELECT verification_status FROM " + table + " WHERE id = :id")
                .param("id", id)
                .query(String.class).single();
    }

    private String shortId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}