
package com.qaryati.audit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuditLogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(username = "admin@qaryati.local", roles = "ADMIN")
    void adminCanGetAllLogs() throws Exception {
        mockMvc.perform(get("/api/v1/audit-logs"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "admin@qaryati.local", roles = "ADMIN")
    void adminCanGetLogsByUser() throws Exception {
        mockMvc.perform(get("/api/v1/audit-logs/user/1"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "admin@qaryati.local", roles = "ADMIN")
    void adminCanGetLogsByEntity() throws Exception {
        mockMvc.perform(get("/api/v1/audit-logs/entity/USER/1"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "admin@qaryati.local", roles = "ADMIN")
    void adminCanGetLogsByAction() throws Exception {
        mockMvc.perform(get("/api/v1/audit-logs/action/CREATE_USER"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "editor.test@example.com", roles = "EDITOR")
    void editorCannotGetLogs() throws Exception {
        mockMvc.perform(get("/api/v1/audit-logs"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "reviewer.test@example.com", roles = "REVIEWER")
    void reviewerCannotGetLogs() throws Exception {
        mockMvc.perform(get("/api/v1/audit-logs"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotGetLogs() throws Exception {
        mockMvc.perform(get("/api/v1/audit-logs"))
                .andExpect(status().isUnauthorized());
    }
}
