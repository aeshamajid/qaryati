
package com.qaryati.verification;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class VerificationReviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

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
                        .content("""
                        {
                            "villageId": 3,
                            "recordType": "VILLAGE",
                            "recordId": 3,
                            "decision": "NEEDS_CHANGES",
                            "reviewNote": "Automated test review"
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.villageId").value(3))
                .andExpect(jsonPath("$.decision").value("NEEDS_CHANGES"));
    }

    @Test
    @WithMockUser(roles = "EDITOR")
    void editorCannotCreateReview() throws Exception {

        mockMvc.perform(post("/api/v1/verification-reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "villageId": 3,
                            "recordType": "VILLAGE",
                            "recordId": 3,
                            "decision": "APPROVED",
                            "reviewNote": "Test"
                        }
                        """))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotCreateReview() throws Exception {

        mockMvc.perform(post("/api/v1/verification-reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "villageId": 3,
                            "recordType": "VILLAGE",
                            "recordId": 3,
                            "decision": "APPROVED",
                            "reviewNote": "Test"
                        }
                        """))
                .andExpect(status().isUnauthorized());
    }
}
