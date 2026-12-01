package com.qaryati.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Access rules and error format of the geocoding endpoint with the real security
 * configuration. The provider is mocked so the tests never call Nominatim.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GeocodingSecurityIntegrationTest {

    private static final String URL = "/api/v1/geocoding";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GeocodingService geocodingService;

    @Test
    void anonymousUserCannotGeocode() throws Exception {
        mockMvc.perform(get(URL).param("villageName", "بيتا").param("governorateName", "نابلس"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @WithMockUser(roles = "REVIEWER")
    void reviewerCannotGeocode() throws Exception {
        mockMvc.perform(get(URL).param("villageName", "بيتا").param("governorateName", "نابلس"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    @WithMockUser(roles = "EDITOR")
    void editorCanGeocode() throws Exception {
        when(geocodingService.geocode("بيتا", "نابلس"))
                .thenReturn(Optional.of(new GeocodingResult(32.142272, 35.2856583)));

        mockMvc.perform(get(URL).param("villageName", "بيتا").param("governorateName", "نابلس"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.latitude").value(32.142272))
                .andExpect(jsonPath("$.longitude").value(35.2856583));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void unknownLocationReturnsNotFoundInSharedErrorFormat() throws Exception {
        when(geocodingService.geocode(anyString(), anyString())).thenReturn(Optional.empty());

        mockMvc.perform(get(URL).param("villageName", "Nowhere").param("governorateName", "نابلس"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Location not found"))
                .andExpect(jsonPath("$.path").value(URL));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void blankVillageNameReturnsBadRequest() throws Exception {
        mockMvc.perform(get(URL).param("villageName", "  ").param("governorateName", "نابلس"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @WithMockUser(roles = "EDITOR")
    void providerTimeoutReturnsServiceUnavailable() throws Exception {
        when(geocodingService.geocode(anyString(), anyString()))
                .thenThrow(new ResourceAccessException("Read timed out"));

        mockMvc.perform(get(URL).param("villageName", "بيتا").param("governorateName", "نابلس"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value("Geocoding service is temporarily unavailable"));
    }

    @Test
    @WithMockUser(roles = "EDITOR")
    void providerRateLimitReturnsServiceUnavailable() throws Exception {
        when(geocodingService.geocode(anyString(), anyString()))
                .thenThrow(HttpClientErrorException.create(
                        HttpStatus.TOO_MANY_REQUESTS, "Too Many Requests", null, null, null));

        mockMvc.perform(get(URL).param("villageName", "بيتا").param("governorateName", "نابلس"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503));
    }
}
