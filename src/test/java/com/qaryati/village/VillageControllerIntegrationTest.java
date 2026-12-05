
package com.qaryati.village;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import com.qaryati.governorate.Governorate;
import com.qaryati.governorate.GovernorateRepository;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VillageControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GovernorateRepository governorateRepository;

    // 1. GET all villages
    @Test
    void getVillagesReturnsPaginatedResponse() throws Exception {
        mockMvc.perform(get("/api/v1/villages")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page.totalElements").isNumber())
                .andExpect(jsonPath("$.page.totalPages").isNumber())
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.size").value(10))
                .andExpect(jsonPath("$.pageable").doesNotExist())
                .andExpect(jsonPath("$.totalElements").doesNotExist());
    }

    // 2. Search by village name
    @Test
    void searchVillagesReturnsOk() throws Exception {
        mockMvc.perform(get("/api/v1/villages")
                        .param("search", "عصيرة"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    // 3. Filter by governorate
    @Test
    void filterByGovernorateReturnsOk() throws Exception {
        mockMvc.perform(get("/api/v1/villages")
                        .param("governorateId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    // 4. Filter by verification status
    @Test
    void filterByStatusReturnsOk() throws Exception {
        mockMvc.perform(get("/api/v1/villages")
                        .param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    // 5. Combined search and filters
    @Test
    void combinedFiltersReturnOk() throws Exception {
        mockMvc.perform(get("/api/v1/villages")
                        .param("search", "عصيرة")
                        .param("governorateId", "1")
                        .param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    // 6. Sort ascending
    @Test
    void sortAscendingReturnsOk() throws Exception {
        mockMvc.perform(get("/api/v1/villages")
                        .param("sortBy", "nameAr")
                        .param("direction", "asc"))
                .andExpect(status().isOk());
    }

    // 7. Sort descending
    @Test
    void sortDescendingReturnsOk() throws Exception {
        mockMvc.perform(get("/api/v1/villages")
                        .param("sortBy", "nameAr")
                        .param("direction", "desc"))
                .andExpect(status().isOk());
    }

    // 8. Empty page
    @Test
    void emptyPageReturnsOk() throws Exception {
        mockMvc.perform(get("/api/v1/villages")
                        .param("page", "999999")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    // 9. Negative page number
    @Test
    void negativePageReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/villages")
                        .param("page", "-1"))
                .andExpect(status().isBadRequest());
    }

    // 10. Zero page size
    @Test
    void zeroPageSizeReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/villages")
                        .param("size", "0"))
                .andExpect(status().isBadRequest());
    }

    // 11. Page size above maximum
    @Test
    void oversizedPageReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/villages")
                        .param("size", "101"))
                .andExpect(status().isBadRequest());
    }

    // 12. Invalid sort field
    @Test
    void invalidSortFieldReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/villages")
                        .param("sortBy", "invalidField"))
                .andExpect(status().isBadRequest());
    }

    // 13. Invalid sort direction
    @Test
    void invalidDirectionReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/villages")
                        .param("direction", "random"))
                .andExpect(status().isBadRequest());
    }

    // 14. Village not found
    @Test
    void nonexistentVillageReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/villages/999999999"))
                .andExpect(status().isNotFound());
    }

    // 15. POST without authentication
    @Test
    void createVillageWithoutAuthReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/v1/villages")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    // 16. PUT without authentication
    @Test
    void updateVillageWithoutAuthReturnsUnauthorized() throws Exception {
        mockMvc.perform(put("/api/v1/villages/1")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    // 17. DELETE without authentication
    @Test
    void deleteVillageWithoutAuthReturnsUnauthorized() throws Exception {
        mockMvc.perform(delete("/api/v1/villages/1"))
                .andExpect(status().isUnauthorized());
    }

    // 18. DELETE nonexistent village
    @Test
    void deleteNonexistentVillageReturnsNotFound() throws Exception {
        mockMvc.perform(delete("/api/v1/villages/999999999")
                        .with(user("testuser").roles("ADMIN")))
                .andExpect(status().isNotFound());
    }

    // 19. DELETE village successfully
    @Test
    @Transactional
    void deleteVillageSuccessfullyReturnsNoContent() throws Exception {

        // Create a temporary governorate
        Governorate governorate = new Governorate();
        governorate.setNameAr("Test Governorate " + java.util.UUID.randomUUID());
        governorate.setNameEn("Test Governorate");
        governorate = governorateRepository.saveAndFlush(governorate);

        // Create a temporary village
        String requestBody = """
                {
                  "governorateId": %d,
                  "nameAr": "Test Village",
                  "nameEn": "Test Village"
                }
                """.formatted(governorate.getId());

        String response = mockMvc.perform(post("/api/v1/villages")
                        .with(user("testuser").roles("ADMIN"))
                        .contentType("application/json")
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        long villageId = new tools.jackson.databind.json.JsonMapper()
                .readTree(response)
                .get("id")
                .asLong();

        // Delete the created village
        mockMvc.perform(delete("/api/v1/villages/" + villageId)
                        .with(user("testuser").roles("ADMIN")))
                .andExpect(status().isNoContent());

        // Verify the village no longer exists
        mockMvc.perform(get("/api/v1/villages/" + villageId))
                .andExpect(status().isNotFound());
    }

    // 20. Reject village creation without Arabic name
    @Test
    void createVillageWithoutArabicNameReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/villages")
                        .with(user("testuser").roles("ADMIN"))
                        .contentType("application/json")
                        .content("""
                                {
                                  "governorateId": 1,
                                  "nameEn": "Test Village"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidStatusReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/villages")
                        .param("status", "INVALID"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Status must be PENDING, VERIFIED or REJECTED"));
    }

    @Test
    void lowercaseStatusReturnsOk() throws Exception {
        mockMvc.perform(get("/api/v1/villages")
                        .param("status", "pending"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void verifiedStatusReturnsOk() throws Exception {
        mockMvc.perform(get("/api/v1/villages")
                        .param("status", "VERIFIED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void rejectedStatusReturnsOk() throws Exception {
        mockMvc.perform(get("/api/v1/villages")
                        .param("status", "REJECTED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void blankStatusReturnsOk() throws Exception {
        mockMvc.perform(get("/api/v1/villages")
                        .param("status", " "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }


    @Test
    @Transactional
    void searchByHistoricalAndAlternativeNamesReturnsUniqueVillage()
            throws Exception {

        String unique = java.util.UUID.randomUUID().toString();

        Governorate governorate = new Governorate();
        governorate.setNameAr("Test Governorate " + unique);
        governorate.setNameEn("Test Governorate " + unique);

        governorate = governorateRepository.saveAndFlush(governorate);

        String villageBody = """
                {
                  "governorateId": %d,
                  "nameAr": "Test Village %s",
                  "nameEn": "Current Village %s"
                }
                """.formatted(governorate.getId(), unique, unique);

        String response = mockMvc.perform(post("/api/v1/villages")
                        .with(user("testuser").roles("ADMIN"))
                        .contentType("application/json")
                        .content(villageBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        long villageId = new tools.jackson.databind.json.JsonMapper()
                .readTree(response)
                .get("id")
                .asLong();

        String historicalName = "Historical " + unique;
        String alternativeName = "Alternative " + unique;

        String historicalBody = """
                {
                  "villageId": %d,
                  "name": "%s",
                  "nameType": "HISTORICAL"
                }
                """.formatted(villageId, historicalName);

        String alternativeBody = """
                {
                  "villageId": %d,
                  "name": "%s",
                  "nameType": "ALTERNATIVE"
                }
                """.formatted(villageId, alternativeName);

        mockMvc.perform(post("/api/v1/village-names")
                        .with(user("testuser").roles("ADMIN"))
                        .contentType("application/json")
                        .content(historicalBody))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/village-names")
                        .with(user("testuser").roles("ADMIN"))
                        .contentType("application/json")
                        .content(alternativeBody))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/villages")
                        .param("search", historicalName))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(villageId));

        mockMvc.perform(get("/api/v1/villages")
                        .param("search", alternativeName))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(villageId));

        mockMvc.perform(get("/api/v1/villages")
                        .param("search", historicalName.toUpperCase(
                                java.util.Locale.ROOT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(villageId));

        mockMvc.perform(get("/api/v1/villages")
                        .param("search", unique)
                        .param("governorateId",
                                governorate.getId().toString())
                        .param("status", "PENDING")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.page.totalPages").value(1))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(villageId));

        mockMvc.perform(get("/api/v1/villages")
                        .param("search", unique)
                        .param("size", "1")
                        .param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content").isEmpty());
    }

}
