package com.qaryati.exception;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Checks that different kinds of errors from different modules
 * all return the same structured JSON ErrorResponse.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ErrorFormatIntegrationTest {

    private static final String MISSING_VILLAGE = "/api/v1/villages/999999999/population-records";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void notFoundReturnsStructuredError() throws Exception {
        mockMvc.perform(get(MISSING_VILLAGE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Village not found with id: 999999999"))
                .andExpect(jsonPath("$.path").value(MISSING_VILLAGE))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @WithMockUser(roles = "EDITOR")
    void validationErrorListsInvalidFields() throws Exception {
        mockMvc.perform(post("/api/v1/villages/1/population-records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"referenceYear": 2017, "populationCount": -5, "recordType": "CENSUS", "sourceId": 1}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("populationCount"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("populationCount cannot be negative"));
    }

    @Test
    void invalidQueryParameterReturnsStructuredError() throws Exception {
        mockMvc.perform(get("/api/v1/villages/1/landmarks").param("type", "CASTLE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(containsString("CASTLE")));
    }

    @Test
    @WithMockUser(roles = "REVIEWER")
    void forbiddenReturnsStructuredError() throws Exception {
        mockMvc.perform(post("/api/v1/villages/1/population-records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"referenceYear": 2017, "populationCount": 3500, "recordType": "CENSUS", "sourceId": 1}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }
    @Test
    void unauthenticatedWriteReturnsStructuredError() throws Exception {
        mockMvc.perform(post("/api/v1/villages/1/population-records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"referenceYear": 2017, "populationCount": 3500, "recordType": "CENSUS", "sourceId": 1}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Authentication is required to access this resource"));
    }
}