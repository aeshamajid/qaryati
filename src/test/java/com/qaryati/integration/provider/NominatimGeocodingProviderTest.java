package com.qaryati.integration.provider;

import com.qaryati.integration.GeocodingResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.Optional;

import static com.qaryati.integration.provider.NominatimTestSupport.ASIRA_ROAD;
import static com.qaryati.integration.provider.NominatimTestSupport.BURQA_NABLUS;
import static com.qaryati.integration.provider.NominatimTestSupport.BURQA_RAMALLAH;
import static com.qaryati.integration.provider.NominatimTestSupport.NABLUS_GOVERNORATE;
import static com.qaryati.integration.provider.NominatimTestSupport.noWaitRateLimiter;
import static com.qaryati.integration.provider.NominatimTestSupport.param;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.hamcrest.Matchers.startsWith;

/**
 * Geocoding cases with fake Nominatim responses, in particular villages that
 * share a name across governorates.
 */
class NominatimGeocodingProviderTest {

    private MockRestServiceServer server;
    private NominatimGeocodingProvider provider;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(NominatimGeocodingProvider.BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        provider = new NominatimGeocodingProvider(noWaitRateLimiter(), builder.build());
    }

    private void expectGovernorateLookup() {
        server.expect(once(), requestTo(startsWith(NominatimGeocodingProvider.BASE_URL + "/search")))
                .andExpect(param("q", "محافظة نابلس"))
                .andExpect(param("polygon_geojson", "1"))
                .andRespond(withSuccess(NABLUS_GOVERNORATE, MediaType.APPLICATION_JSON));
    }

    private void expectVillageSearch(String village, String body) {
        server.expect(once(), requestTo(startsWith(NominatimGeocodingProvider.BASE_URL + "/search")))
                .andExpect(param("q", village))
                .andExpect(param("viewbox", "35.13,32.33,35.48,32.05"))
                .andExpect(param("bounded", "1"))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
    }

    @Test
    void sameNameVillageInAnotherGovernorateIsSkipped() {
        expectGovernorateLookup();
        // Ramallah's برقة comes first; only the one inside Nablus governorate may be returned
        expectVillageSearch("برقة", "[" + BURQA_RAMALLAH + "," + BURQA_NABLUS + "]");

        Optional<GeocodingResult> result = provider.geocode("برقة", "نابلس");

        assertThat(result).contains(new GeocodingResult(32.2988882, 35.1952164));
        server.verify();
    }

    @Test
    void villageOnlyFoundInAnotherGovernorateIsNotReturned() {
        expectGovernorateLookup();
        expectVillageSearch("برقة", "[" + BURQA_RAMALLAH + "]");

        assertThat(provider.geocode("برقة", "نابلس")).isEmpty();
        server.verify();
    }

    @Test
    void resultThatIsNotASettlementIsIgnored() {
        expectGovernorateLookup();
        expectVillageSearch("عصيرة الشمالية", ASIRA_ROAD);

        assertThat(provider.geocode("عصيرة الشمالية", "نابلس")).isEmpty();
        server.verify();
    }

    @Test
    void governorateBoundaryIsLookedUpOnlyOnce() {
        expectGovernorateLookup();
        expectVillageSearch("برقة", "[" + BURQA_NABLUS + "]");
        expectVillageSearch("سبسطية", """
                [{"category":"place","type":"village","lat":"32.2758129","lon":"35.1952115",
                  "address":{"village":"سبسطية","country_code":"ps"}}]
                """);

        assertThat(provider.geocode("برقة", "نابلس")).isPresent();
        assertThat(provider.geocode("سبسطية", "نابلس")).isPresent();
        server.verify();
    }

    @Test
    void unknownGovernorateReturnsNothingWithoutSearchingTheVillage() {
        server.expect(once(), requestTo(startsWith(NominatimGeocodingProvider.BASE_URL + "/search")))
                .andExpect(param("q", "محافظة غير موجودة"))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        assertThat(provider.geocode("برقة", "غير موجودة")).isEmpty();
        server.verify();
    }

    @Test
    void cityResultForTheGovernorateNameIsNotUsedAsBoundary() {
        server.expect(once(), requestTo(startsWith(NominatimGeocodingProvider.BASE_URL + "/search")))
                .andRespond(withSuccess("""
                        [{"category":"place","type":"town","name":"نابلس",
                          "boundingbox":["32.20","32.25","35.21","35.28"]}]
                        """, MediaType.APPLICATION_JSON));

        assertThat(provider.findGovernorate("نابلس")).isEmpty();
        server.verify();
    }

    @Test
    void governorateQueryNamesTheGovernorateNotTheCity() {
        assertThat(NominatimGeocodingProvider.governorateQuery("نابلس")).isEqualTo("محافظة نابلس");
        assertThat(NominatimGeocodingProvider.governorateQuery("محافظة نابلس")).isEqualTo("محافظة نابلس");
        assertThat(NominatimGeocodingProvider.governorateQuery("Nablus")).isEqualTo("Nablus Governorate");
        assertThat(NominatimGeocodingProvider.governorateQuery("Nablus Governorate")).isEqualTo("Nablus Governorate");
    }
}
