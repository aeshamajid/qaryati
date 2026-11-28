
package com.qaryati.nearbyplace;
import tools.jackson.databind.ObjectMapper;
import com.qaryati.governorate.Governorate;
import com.qaryati.governorate.GovernorateRepository;

import com.qaryati.village.Village;
import com.qaryati.village.VillageRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class NearbyPlaceControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private GovernorateRepository governorateRepository;

    @Autowired
    private VillageRepository villageRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private UsernamePasswordAuthenticationToken testUser() {
        return new UsernamePasswordAuthenticationToken(
                "test-user",
                "test-password",
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }

    private Long createTestVillage() {
        Governorate governorate = new Governorate();
        governorate.setNameAr("محافظة اختبار " + UUID.randomUUID());
        governorate.setNameEn("Test Governorate");

        Governorate savedGovernorate =
                governorateRepository.saveAndFlush(governorate);

        Village village = new Village();
        village.setGovernorate(savedGovernorate);
        village.setNameAr("قرية اختبار");
        village.setNameEn("Test Village");

        return villageRepository.saveAndFlush(village).getId();
    }

    private Long createTestSource() {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO sources (title, source_type)
                VALUES (?, ?)
                RETURNING id
                """,
                Long.class,
                "Integration Test Source",
                "BOOK"
        );
    }

    private String validRequest(Long villageId, Long sourceId)
            throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "villageId", villageId,
                "sourceId", sourceId,
                "placeName", "Test Place",
                "placeType", "LANDMARK",
                "direction", "NORTH",
                "distanceKm", 2.5
        ));
    }

    @Test
    void getNearbyPlacesForMissingVillageReturns404()
            throws Exception {
        mockMvc.perform(get(
                "/api/v1/nearby-places/village/{villageId}",
                Long.MAX_VALUE
        )).andExpect(status().isNotFound());
    }

    @Test
    void getNearbyPlacesWithInvalidIdReturns400()
            throws Exception {
        mockMvc.perform(get(
                "/api/v1/nearby-places/village/abc"
        )).andExpect(status().isBadRequest());
    }

    @Test
    void getNearbyPlacesForExistingVillageReturns200()
            throws Exception {
        Long villageId = createTestVillage();

        mockMvc.perform(get(
                        "/api/v1/nearby-places/village/{villageId}",
                        villageId
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void postWithoutAuthenticationReturns401()
            throws Exception {
        Long villageId = createTestVillage();
        Long sourceId = createTestSource();

        mockMvc.perform(post("/api/v1/nearby-places")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest(villageId, sourceId)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void postMissingVillageIdReturns400()
            throws Exception {
        Long sourceId = createTestSource();

        String body = objectMapper.writeValueAsString(Map.of(
                "sourceId", sourceId,
                "placeName", "Test Place",
                "placeType", "LANDMARK"
        ));

        mockMvc.perform(post("/api/v1/nearby-places")
                        .with(authentication(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postBlankPlaceNameReturns400()
            throws Exception {
        Long villageId = createTestVillage();
        Long sourceId = createTestSource();

        String body = objectMapper.writeValueAsString(Map.of(
                "villageId", villageId,
                "sourceId", sourceId,
                "placeName", " ",
                "placeType", "LANDMARK"
        ));

        mockMvc.perform(post("/api/v1/nearby-places")
                        .with(authentication(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postBlankPlaceTypeReturns400()
            throws Exception {
        Long villageId = createTestVillage();
        Long sourceId = createTestSource();

        String body = objectMapper.writeValueAsString(Map.of(
                "villageId", villageId,
                "sourceId", sourceId,
                "placeName", "Test Place",
                "placeType", " "
        ));

        mockMvc.perform(post("/api/v1/nearby-places")
                        .with(authentication(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postMissingSourceIdReturns400()
            throws Exception {
        Long villageId = createTestVillage();

        String body = objectMapper.writeValueAsString(Map.of(
                "villageId", villageId,
                "placeName", "Test Place",
                "placeType", "LANDMARK"
        ));

        mockMvc.perform(post("/api/v1/nearby-places")
                        .with(authentication(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postNegativeDistanceReturns400()
            throws Exception {
        Long villageId = createTestVillage();
        Long sourceId = createTestSource();

        String body = objectMapper.writeValueAsString(Map.of(
                "villageId", villageId,
                "sourceId", sourceId,
                "placeName", "Test Place",
                "placeType", "LANDMARK",
                "distanceKm", -2.5
        ));

        mockMvc.perform(post("/api/v1/nearby-places")
                        .with(authentication(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postMissingVillageReturns404()
            throws Exception {
        Long sourceId = createTestSource();

        mockMvc.perform(post("/api/v1/nearby-places")
                        .with(authentication(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest(Long.MAX_VALUE, sourceId)))
                .andExpect(status().isNotFound());
    }

    @Test
    void postMissingSourceReturns400()
            throws Exception {
        Long villageId = createTestVillage();

        mockMvc.perform(post("/api/v1/nearby-places")
                        .with(authentication(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest(villageId, Long.MAX_VALUE)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postVillageNearbyItselfReturns400()
            throws Exception {
        Long villageId = createTestVillage();
        Long sourceId = createTestSource();

        String body = objectMapper.writeValueAsString(Map.of(
                "villageId", villageId,
                "nearbyVillageId", villageId,
                "sourceId", sourceId,
                "placeName", "Test Place",
                "placeType", "VILLAGE"
        ));

        mockMvc.perform(post("/api/v1/nearby-places")
                        .with(authentication(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postMissingNearbyVillageReturns404()
            throws Exception {
        Long villageId = createTestVillage();
        Long sourceId = createTestSource();

        String body = objectMapper.writeValueAsString(Map.of(
                "villageId", villageId,
                "nearbyVillageId", Long.MAX_VALUE,
                "sourceId", sourceId,
                "placeName", "Test Place",
                "placeType", "VILLAGE"
        ));

        mockMvc.perform(post("/api/v1/nearby-places")
                        .with(authentication(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isNotFound());
    }

    @Test
    void postValidNearbyPlaceReturns201()
            throws Exception {
        Long villageId = createTestVillage();
        Long sourceId = createTestSource();

        mockMvc.perform(post("/api/v1/nearby-places")
                        .with(authentication(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest(villageId, sourceId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.villageId").value(villageId))
                .andExpect(jsonPath("$.placeName").value("Test Place"))
                .andExpect(jsonPath("$.verificationStatus").value("PENDING"));
    }

    @Test
    void createdNearbyPlaceAppearsInGet()
            throws Exception {
        Long villageId = createTestVillage();
        Long sourceId = createTestSource();

        mockMvc.perform(post("/api/v1/nearby-places")
                        .with(authentication(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest(villageId, sourceId)))
                .andExpect(status().isCreated());

        mockMvc.perform(get(
                        "/api/v1/nearby-places/village/{villageId}",
                        villageId
                ))
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$[?(@.placeName == 'Test Place')]"
                ).isNotEmpty());
    }
}
