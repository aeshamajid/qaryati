package com.qaryati.content;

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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Security tests for the village content endpoints with the real security configuration:
 * reading is public, ADMIN/EDITOR can create and update, only ADMIN can delete.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ContentSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbc;

    private Long villageId;
    private Long sourceId;

    @BeforeEach
    void seedTestData() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        Long governorateId = jdbc.sql("INSERT INTO governorates (name_ar) VALUES (:name) RETURNING id")
                .param("name", "Test Governorate " + suffix)
                .query(Long.class).single();

        sourceId = jdbc.sql("INSERT INTO sources (title, source_type) VALUES ('Test Source', 'BOOK') RETURNING id")
                .query(Long.class).single();

        villageId = jdbc.sql("INSERT INTO villages (governorate_id, name_ar) VALUES (:gov, :name) RETURNING id")
                .param("gov", governorateId)
                .param("name", "Test Village " + suffix)
                .query(Long.class).single();
    }

    // ---------- public reading ----------

    @Test
    void anonymousUserCanReadPopulationHistory() throws Exception {
        mockMvc.perform(get(populationUrl()))
                .andExpect(status().isOk());
    }

    @Test
    void anonymousUserCanReadLandmarks() throws Exception {
        mockMvc.perform(get("/api/v1/villages/" + villageId + "/landmarks"))
                .andExpect(status().isOk());
    }

    // ---------- creating ----------

    @Test
    void anonymousUserCannotCreatePopulationRecord() throws Exception {
        mockMvc.perform(post(populationUrl())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(populationJson()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "REVIEWER")
    void reviewerCannotCreatePopulationRecord() throws Exception {
        mockMvc.perform(post(populationUrl())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(populationJson()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "EDITOR")
    void editorCanCreatePopulationRecord() throws Exception {
        mockMvc.perform(post(populationUrl())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(populationJson()))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "EDITOR")
    void editorCanCreateVillageHistory() throws Exception {
        mockMvc.perform(put("/api/v1/villages/" + villageId + "/history")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"overview": "An old village.", "sourceId": %d}
                                """.formatted(sourceId)))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "REVIEWER")
    void reviewerCannotChangeVillageHistory() throws Exception {
        mockMvc.perform(put("/api/v1/villages/" + villageId + "/history")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"overview": "An old village.", "sourceId": %d}
                                """.formatted(sourceId)))
                .andExpect(status().isForbidden());
    }

    // ---------- deleting ----------

    @Test
    @WithMockUser(roles = "EDITOR")
    void editorCannotDeletePopulationRecord() throws Exception {
        Long recordId = insertPopulationRecord();

        mockMvc.perform(delete(populationUrl() + "/" + recordId))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanDeletePopulationRecord() throws Exception {
        Long recordId = insertPopulationRecord();

        mockMvc.perform(delete(populationUrl() + "/" + recordId))
                .andExpect(status().isNoContent());
    }

    // ---------- helpers ----------

    private String populationUrl() {
        return "/api/v1/villages/" + villageId + "/population-records";
    }

    private String populationJson() {
        return """
                {"referenceYear": 2017, "populationCount": 3500, "recordType": "CENSUS", "sourceId": %d}
                """.formatted(sourceId);
    }

    private Long insertPopulationRecord() {
        return jdbc.sql("""
                INSERT INTO population_records (village_id, reference_year, population_count, record_type, source_id)
                VALUES (:village, 2017, 3500, 'CENSUS', :source) RETURNING id
                """)
                .param("village", villageId)
                .param("source", sourceId)
                .query(Long.class).single();
    }
}