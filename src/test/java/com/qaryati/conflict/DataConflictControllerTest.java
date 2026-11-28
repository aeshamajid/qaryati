
package com.qaryati.conflict;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class DataConflictControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private String createConflictJson() {
        return """
                {
                    "villageId": 3,
                    "fieldName": "population",
                    "recordType": "VILLAGE",
                    "recordId": 3,
                    "description": "Population values do not match",
                    "firstValue": "2500",
                    "secondValue": "3000",
                    "firstSourceId": 3,
                    "secondSourceId": 4
                }
                """;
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

        mockMvc.perform(get("/api/v1/data-conflicts/village/3"))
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

        Long id;

        // Create conflict using ADMIN
        id = createConflictAsAdmin();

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

        Integer id = JsonPath.read(
                result.getResponse().getContentAsString(),
                "$.id"
        );

        return id.longValue();
    }
}
