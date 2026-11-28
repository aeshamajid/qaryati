package com.qaryati.content;

import com.jayway.jsonpath.JsonPath;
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

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Checks that content changes made through the API are recorded in the audit log
 * with the acting user, the action and the old/new values.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ContentAuditIntegrationTest {

    private static final String EDITOR = "editor.audit@example.com";
    private static final String ADMIN = "admin.audit@example.com";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbc;

    private Long villageId;
    private Long sourceId;
    private Long editorUserId;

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

        editorUserId = createUser(EDITOR, "EDITOR");
        createUser(ADMIN, "ADMIN");
    }

    @Test
    @WithMockUser(username = EDITOR, roles = "EDITOR")
    void creatingRecordIsAuditedWithTheActingUser() throws Exception {
        Long recordId = createPopulationRecord(3500);

        List<Map<String, Object>> logs = auditLogs("POPULATION_RECORD", recordId);

        assertThat(logs).hasSize(1);
        assertThat(logs.get(0).get("action")).isEqualTo("CREATE");
        assertThat(logs.get(0).get("actor_user_id")).isEqualTo(editorUserId);
        assertThat(logs.get(0).get("old_values")).isNull();
        assertThat((String) logs.get(0).get("new_values")).contains("3500");
    }

    @Test
    @WithMockUser(username = EDITOR, roles = "EDITOR")
    void updatingRecordStoresOldAndNewValues() throws Exception {
        Long recordId = createPopulationRecord(3500);

        mockMvc.perform(put(populationUrl() + "/" + recordId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(populationJson(4200)))
                .andExpect(status().isOk());

        List<Map<String, Object>> logs = auditLogs("POPULATION_RECORD", recordId);

        assertThat(logs).extracting(log -> log.get("action")).containsExactly("CREATE", "UPDATE");
        assertThat((String) logs.get(1).get("old_values")).contains("3500");
        assertThat((String) logs.get(1).get("new_values")).contains("4200");
    }

    @Test
    @WithMockUser(username = EDITOR, roles = "EDITOR")
    void deletingRecordIsAuditedWithItsLastValues() throws Exception {
        Long recordId = createPopulationRecord(3500);

        mockMvc.perform(delete(populationUrl() + "/" + recordId)
                        .with(user(ADMIN).roles("ADMIN")))
                .andExpect(status().isNoContent());

        List<Map<String, Object>> logs = auditLogs("POPULATION_RECORD", recordId);

        assertThat(logs).extracting(log -> log.get("action")).containsExactly("CREATE", "DELETE");
        assertThat((String) logs.get(1).get("old_values")).contains("3500");
        assertThat(logs.get(1).get("new_values")).isNull();
    }

    // ---------- helpers ----------

    private Long createPopulationRecord(int count) throws Exception {
        String body = mockMvc.perform(post(populationUrl())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(populationJson(count)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Number id = JsonPath.read(body, "$.id");
        return id.longValue();
    }

    private String populationUrl() {
        return "/api/v1/villages/" + villageId + "/population-records";
    }

    private String populationJson(int count) {
        return """
                {"referenceYear": 2017, "populationCount": %d, "recordType": "CENSUS", "sourceId": %d}
                """.formatted(count, sourceId);
    }

    private List<Map<String, Object>> auditLogs(String entityType, Long entityId) {
        return jdbc.sql("""
                SELECT action, actor_user_id, old_values::text AS old_values, new_values::text AS new_values
                FROM audit_logs
                WHERE entity_type = :type AND entity_id = :id
                ORDER BY id
                """)
                .param("type", entityType)
                .param("id", entityId)
                .query().listOfRows();
    }

    private Long createUser(String email, String role) {
        return jdbc.sql("""
                INSERT INTO users (full_name, email, password_hash, role)
                VALUES (:name, :email, 'not-used-in-tests', :role)
                RETURNING id
                """)
                .param("name", "Audit Test " + role)
                .param("email", email)
                .param("role", role)
                .query(Long.class).single();
    }
}