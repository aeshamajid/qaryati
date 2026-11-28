package com.qaryati.conflict;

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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Data conflict API tests. Each test seeds its own village, sources and users,
 * and the transaction is rolled back afterwards, so the tests do not depend on
 * existing data and run on any machine.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class DataConflictControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbc;

    private Long villageId;
    private Long firstSourceId;
    private Long secondSourceId;

    @BeforeEach
    void seedTestData() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        Long governorateId = jdbc.sql("INSERT INTO governorates (name_ar) VALUES (:name) RETURNING id")
                .param("name", "Test Governorate " + suffix)
                .query(Long.class).single();

        firstSourceId = jdbc.sql("INSERT INTO sources (title, source_type) VALUES ('Source A', 'BOOK') RETURNING id")
                .query(Long.class).single();

        secondSourceId = jdbc.sql("INSERT INTO sources (title, source_type) VALUES ('Source B', 'BOOK') RETURNING id")
                .query(Long.class).single();

        villageId = jdbc.sql("INSERT INTO villages (governorate_id, name_ar) VALUES (:gov, :name) RETURNING id")
                .param("gov", governorateId)
                .param("name", "Test Village " + suffix)
                .query(Long.class).single();

        // Users referenced by @WithMockUser usernames, in case the service looks them up by email
        createUserIfMissing("admin@qaryati.local", "ADMIN");
        createUserIfMissing("editor.test@example.com", "EDITOR");
        createUserIfMissing("reviewer.test@example.com", "REVIEWER");
    }

    private void createUserIfMissing(String email, String role) {
        jdbc.sql("""
                INSERT INTO users (full_name, email, password_hash, role)
                VALUES (:name, :email, 'not-used-in-tests', :role)
                ON CONFLICT (email) DO NOTHING
                """)
                .param("name", "Test " + role)
                .param("email", email)
                .param("role", role)
                .update();
    }

    private String createConflictJson() {
        return """
                {
                    "villageId": %d,
                    "fieldName": "population",
                    "recordType": "VILLAGE",
                    "recordId": %d,
                    "description": "Population values do not match",
                    "firstValue": "2500",
                    "secondValue": "3000",
                    "firstSourceId": %d,
                    "secondSourceId": %d
                }
                """.formatted(villageId, villageId, firstSourceId, secondSourceId);
    }

    private Long createConflictAndGetId() throws Exception {

        MvcResult result = mockMvc.perform(
                        post("/api/v1/data-conflicts")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createConflictJson()))
                .andExpect(status().isCreated())
                .andReturn();

        Number id = JsonPath.read(
                result.getResponse().getContentAsString(), "$.id");

        return id.longValue();
    }

    @Test
    @WithMockUser(username = "admin@qaryati.local", roles = "ADMIN")
    void adminCanCreateConflict() throws Exception {

        mockMvc.perform(post("/api/v1/data-conflicts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createConflictJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    @WithMockUser(username = "editor.test@example.com", roles = "EDITOR")
    void editorCanCreateConflict() throws Exception {

        mockMvc.perform(post("/api/v1/data-conflicts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createConflictJson()))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "REVIEWER")
    void reviewerCannotCreateConflict() throws Exception {

        mockMvc.perform(post("/api/v1/data-conflicts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createConflictJson()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanGetAllConflicts() throws Exception {

        mockMvc.perform(get("/api/v1/data-conflicts"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "REVIEWER")
    void reviewerCanGetAllConflicts() throws Exception {

        mockMvc.perform(get("/api/v1/data-conflicts"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "EDITOR")
    void editorCannotGetAllConflicts() throws Exception {

        mockMvc.perform(get("/api/v1/data-conflicts"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@qaryati.local", roles = "ADMIN")
    void adminCanGetConflictById() throws Exception {

        Long id = createConflictAndGetId();

        mockMvc.perform(get("/api/v1/data-conflicts/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanGetConflictsByVillage() throws Exception {

        mockMvc.perform(get("/api/v1/data-conflicts/village/" + villageId))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanGetConflictsByStatus() throws Exception {

        mockMvc.perform(get("/api/v1/data-conflicts/status/OPEN"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "reviewer.test@example.com", roles = "REVIEWER")
    void reviewerCanResolveConflict() throws Exception {

        // Create conflict using ADMIN
        Long id = createConflictAsAdmin();

        // Resolve conflict using REVIEWER
        mockMvc.perform(patch("/api/v1/data-conflicts/" + id + "/resolve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {
                        "resolutionNote": "Verified population value is 3000"
                    }
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolutionNote")
                        .value("Verified population value is 3000"));
    }

    @Test
    @WithMockUser(roles = "EDITOR")
    void editorCannotResolveConflict() throws Exception {

        mockMvc.perform(patch("/api/v1/data-conflicts/1/resolve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "resolutionNote": "Test"
                        }
                        """))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotGetConflicts() throws Exception {

        mockMvc.perform(get("/api/v1/data-conflicts"))
                .andExpect(status().isUnauthorized());
    }

    private Long createConflictAsAdmin() throws Exception {

        MvcResult result = mockMvc.perform(post("/api/v1/data-conflicts")
                        .with(user("admin@qaryati.local").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createConflictJson()))
                .andExpect(status().isCreated())
                .andReturn();

        Number id = JsonPath.read(
                result.getResponse().getContentAsString(),
                "$.id"
        );

        return id.longValue();
    }
}