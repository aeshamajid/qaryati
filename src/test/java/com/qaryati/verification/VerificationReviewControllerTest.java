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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verification review API tests. Each test seeds its own village and reviewer
 * and the transaction is rolled back, so the tests run on any machine.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class VerificationReviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbc;

    private Long villageId;

    @BeforeEach
    void seedTestData() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        Long governorateId = jdbc.sql("INSERT INTO governorates (name_ar) VALUES (:name) RETURNING id")
                .param("name", "Test Governorate " + suffix)
                .query(Long.class).single();

        villageId = jdbc.sql("INSERT INTO villages (governorate_id, name_ar) VALUES (:gov, :name) RETURNING id")
                .param("gov", governorateId)
                .param("name", "Test Village " + suffix)
                .query(Long.class).single();

        // Users referenced by @WithMockUser usernames, in case the service looks them up by email
        createUserIfMissing("admin@qaryati.local", "ADMIN");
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

    private String reviewJson(String decision, String note) {
        return """
                {
                    "villageId": %d,
                    "recordType": "VILLAGE",
                    "recordId": %d,
                    "decision": "%s",
                    "reviewNote": "%s"
                }
                """.formatted(villageId, villageId, decision, note);
    }

    @Test
    @WithMockUser(username = "admin@qaryati.local", roles = "ADMIN")
    void adminCanGetAllReviews() throws Exception {

        mockMvc.perform(get("/api/v1/verification-reviews"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "reviewer.test@example.com", roles = "REVIEWER")
    void reviewerCanGetAllReviews() throws Exception {

        mockMvc.perform(get("/api/v1/verification-reviews"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "EDITOR")
    void editorCannotGetAllReviews() throws Exception {

        mockMvc.perform(get("/api/v1/verification-reviews"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotGetAllReviews() throws Exception {

        mockMvc.perform(get("/api/v1/verification-reviews"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "reviewer.test@example.com", roles = "REVIEWER")
    void reviewerCanCreateReview() throws Exception {

        mockMvc.perform(post("/api/v1/verification-reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewJson("NEEDS_CHANGES", "Automated test review")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.villageId").value(villageId))
                .andExpect(jsonPath("$.decision").value("NEEDS_CHANGES"));
    }

    @Test
    @WithMockUser(roles = "EDITOR")
    void editorCannotCreateReview() throws Exception {

        mockMvc.perform(post("/api/v1/verification-reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewJson("APPROVED", "Test")))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotCreateReview() throws Exception {

        mockMvc.perform(post("/api/v1/verification-reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewJson("APPROVED", "Test")))
                .andExpect(status().isUnauthorized());
    }
}