package com.qaryati.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * User API tests. Each test seeds its own user and the transaction is rolled back,
 * so the tests do not depend on existing user ids and run on any machine.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbc;

    private Long userId;

    @BeforeEach
    void seedUser() {
        userId = jdbc.sql("""
                INSERT INTO users (full_name, email, password_hash, role)
                VALUES (:name, :email, 'not-used-in-tests', 'EDITOR')
                RETURNING id
                """)
                .param("name", "Seeded Test User")
                .param("email", "seeded-" + UUID.randomUUID() + "@example.com")
                .query(Long.class).single();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanGetAllUsers() throws Exception {

        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "EDITOR")
    void editorCannotGetAllUsers() throws Exception {

        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotGetAllUsers() throws Exception {

        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanCreateUser() throws Exception {

        String email = "testuser-" + UUID.randomUUID() + "@example.com";

        mockMvc.perform(post("/api/v1/users")
                        .contentType("application/json")
                        .content("""
                        {
                            "fullName": "Test User",
                            "email": "%s",
                            "password": "Test12345!",
                            "role": "EDITOR"
                        }
                        """.formatted(email)))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "EDITOR")
    void editorCannotCreateUser() throws Exception {

        mockMvc.perform(post("/api/v1/users")
                        .contentType("application/json")
                        .content("""
                        {
                            "fullName": "Another User",
                            "email": "another@example.com",
                            "password": "Test12345!",
                            "role": "EDITOR"
                        }
                        """))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotCreateUser() throws Exception {

        mockMvc.perform(post("/api/v1/users")
                        .contentType("application/json")
                        .content("""
                        {
                            "fullName": "New User",
                            "email": "newuser@example.com",
                            "password": "Test12345!",
                            "role": "EDITOR"
                        }
                        """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanGetUserById() throws Exception {

        mockMvc.perform(get("/api/v1/users/" + userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanUpdateUser() throws Exception {

        String email = "updated-" + UUID.randomUUID() + "@example.com";

        mockMvc.perform(put("/api/v1/users/" + userId)
                        .contentType("application/json")
                        .content("""
                        {
                            "fullName": "Updated Test User",
                            "email": "%s"
                        }
                        """.formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Updated Test User"))
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanDeactivateUser() throws Exception {

        mockMvc.perform(patch("/api/v1/users/" + userId + "/status")
                        .contentType("application/json")
                        .content("""
                    {
                        "active": false
                    }
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    @WithMockUser(roles = "EDITOR")
    void editorCannotDeactivateUser() throws Exception {

        mockMvc.perform(patch("/api/v1/users/" + userId + "/status")
                        .contentType("application/json")
                        .content("""
                    {
                        "active": false
                    }
                    """))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanUpdateUserRole() throws Exception {

        mockMvc.perform(patch("/api/v1/users/" + userId + "/role")
                        .contentType("application/json")
                        .content("""
                    {
                        "role": "REVIEWER"
                    }
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("REVIEWER"));
    }

    @Test
    @WithMockUser(roles = "EDITOR")
    void editorCannotUpdateUserRole() throws Exception {

        mockMvc.perform(patch("/api/v1/users/" + userId + "/role")
                        .contentType("application/json")
                        .content("""
                    {
                        "role": "REVIEWER"
                    }
                    """))
                .andExpect(status().isForbidden());
    }
}