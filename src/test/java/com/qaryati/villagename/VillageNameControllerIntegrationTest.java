
package com.qaryati.villagename;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.qaryati.governorate.Governorate;
import com.qaryati.governorate.GovernorateRepository;
import com.qaryati.village.Village;
import com.qaryati.village.VillageRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class VillageNameControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GovernorateRepository governorateRepository;

    @Autowired
    private VillageRepository villageRepository;

    private UsernamePasswordAuthenticationToken testUser() {
        return new UsernamePasswordAuthenticationToken(
                "test-user",
                "test-password",
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }

    private Long createTestVillage() {
        Governorate governorate = new Governorate();
        governorate.setNameAr("محافظة اختبار " + java.util.UUID.randomUUID());
        governorate.setNameEn("Test Governorate");

        Governorate savedGovernorate =
                governorateRepository.saveAndFlush(governorate);

        Village village = new Village();
        village.setGovernorate(savedGovernorate);
        village.setNameAr("قرية اختبار");
        village.setNameEn("Test Village");

        Village savedVillage = villageRepository.saveAndFlush(village);

        return savedVillage.getId();
    }

    // 1. Nonexistent village returns 404
    @Test
    void nonexistentVillageReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/village-names/village/999999999"))
                .andExpect(status().isNotFound());
    }

    // 2. POST without authentication returns 401
    @Test
    void createWithoutAuthenticationReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/v1/village-names")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    // 3. Invalid village ID format returns 400
    @Test
    void invalidVillageIdReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/village-names/village/abc"))
                .andExpect(status().isBadRequest());
    }

    // 4. Negative village ID returns 404
    @Test
    void negativeVillageIdReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/village-names/village/-1"))
                .andExpect(status().isNotFound());
    }

    // 5. Zero village ID returns 404
    @Test
    void zeroVillageIdReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/village-names/village/0"))
                .andExpect(status().isNotFound());
    }

    // 6. Missing fields without auth returns 401
    @Test
    void invalidCreateRequestWithoutAuthReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/v1/village-names")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "villageId": null,
                                  "name": "",
                                  "nameType": ""
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    // 7. Valid-looking request without auth returns 401
    @Test
    void validCreateRequestWithoutAuthReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/v1/village-names")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "villageId": 1,
                                  "name": "Test Name",
                                  "nameType": "ALTERNATIVE",
                                  "sourceId": null
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    // 8. Missing villageId returns 400
    @Test
    void missingVillageIdReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/village-names")
                        .with(authentication(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Test Name",
                                  "nameType": "ALTERNATIVE"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    // 9. Blank name returns 400
    @Test
    void blankNameReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/village-names")
                        .with(authentication(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "villageId": 1,
                                  "name": "",
                                  "nameType": "ALTERNATIVE"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    // 10. Blank nameType returns 400
    @Test
    void blankNameTypeReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/village-names")
                        .with(authentication(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "villageId": 1,
                                  "name": "Test Name",
                                  "nameType": ""
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    // 11. Nonexistent village returns 404 on POST
    @Test
    void createWithNonexistentVillageReturnsNotFound() throws Exception {
        mockMvc.perform(post("/api/v1/village-names")
                        .with(authentication(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "villageId": 999999999,
                                  "name": "Test Name",
                                  "nameType": "ALTERNATIVE"
                                }
                                """))
                .andExpect(status().isNotFound());
    }


    @Test
    void createVillageNameReturnsCreated() throws Exception {
        Long villageId = createTestVillage();

        String requestBody = """
            {
              "villageId": %d,
              "name": "Integration Test Name",
              "nameType": "ALTERNATIVE",
              "sourceId": null
            }
            """.formatted(villageId);

        mockMvc.perform(post("/api/v1/village-names")
                        .with(authentication(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.villageId").value(villageId))
                .andExpect(jsonPath("$.name").value("Integration Test Name"))
                .andExpect(jsonPath("$.verificationStatus").value("PENDING"));
    }


    @Test
    void getExistingVillageNamesReturnsOk() throws Exception {
        Long villageId = createTestVillage();

        mockMvc.perform(get(
                        "/api/v1/village-names/village/{villageId}",
                        villageId
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }


}
