package com.qaryati.integration.provider;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.qaryati.integration.GeocodingProvider;
import com.qaryati.integration.GeocodingResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.Optional;

import static com.qaryati.integration.provider.NominatimTestSupport.BURQA_NABLUS;
import static com.qaryati.integration.provider.NominatimTestSupport.NABLUS_GOVERNORATE;
import static com.qaryati.integration.provider.NominatimTestSupport.noWaitRateLimiter;
import static com.qaryati.integration.provider.NominatimTestSupport.param;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Caching, retry and timeout of the real provider bean, with the same Spring
 * proxies (@Cacheable, @Retryable) as in the application.
 */
@SpringJUnitConfig(NominatimResilienceTest.Config.class)
// A fresh provider per test: the governorate boundary it keeps must not leak between tests
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class NominatimResilienceTest {

    private static final String SEARCH = NominatimGeocodingProvider.BASE_URL + "/search";

    // Class-based proxies, as Spring Boot creates them in the application
    @Configuration
    @EnableCaching(proxyTargetClass = true)
    @EnableResilientMethods(proxyTargetClass = true)
    static class Config {

        @Bean
        RestClient.Builder nominatimBuilder() {
            return RestClient.builder().baseUrl(NominatimGeocodingProvider.BASE_URL);
        }

        @Bean
        MockRestServiceServer server(RestClient.Builder nominatimBuilder) {
            return MockRestServiceServer.bindTo(nominatimBuilder).build();
        }

        @Bean
        NominatimGeocodingProvider provider(RestClient.Builder nominatimBuilder, MockRestServiceServer server) {
            return new NominatimGeocodingProvider(noWaitRateLimiter(), nominatimBuilder.build());
        }

        @Bean
        CacheManager cacheManager() {
            CaffeineCacheManager manager = new CaffeineCacheManager("geocoding");
            manager.setCaffeine(Caffeine.newBuilder().maximumSize(1000).expireAfterWrite(Duration.ofHours(24)));
            return manager;
        }
    }

    @Autowired
    private GeocodingProvider provider;

    @Autowired
    private MockRestServiceServer server;

    private void expectGovernorate() {
        server.expect(once(), requestTo(startsWith(SEARCH)))
                .andExpect(param("q", "محافظة نابلس"))
                .andRespond(withSuccess(NABLUS_GOVERNORATE, MediaType.APPLICATION_JSON));
    }

    @Test
    void repeatedLookupIsServedFromTheCache() {
        expectGovernorate();
        server.expect(once(), requestTo(startsWith(SEARCH)))
                .andExpect(param("q", "برقة"))
                .andRespond(withSuccess("[" + BURQA_NABLUS + "]", MediaType.APPLICATION_JSON));

        Optional<GeocodingResult> first = provider.geocode("برقة", "نابلس");
        Optional<GeocodingResult> second = provider.geocode("برقة", "نابلس");

        assertThat(first).isPresent();
        assertThat(second).isEqualTo(first);
        server.verify(); // only one village request reached Nominatim
    }

    @Test
    void notFoundIsNotCached() {
        expectGovernorate();
        server.expect(once(), requestTo(startsWith(SEARCH)))
                .andExpect(param("q", "برقة"))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo(startsWith(SEARCH)))
                .andExpect(param("q", "برقة"))
                .andRespond(withSuccess("[" + BURQA_NABLUS + "]", MediaType.APPLICATION_JSON));

        assertThat(provider.geocode("برقة", "نابلس")).isEmpty();
        // asked again (for example after OpenStreetMap was corrected): Nominatim is called again
        assertThat(provider.geocode("برقة", "نابلس")).isPresent();
        server.verify();
    }

    @Test
    void timeoutIsRetriedOnce() {
        expectGovernorate();
        server.expect(once(), requestTo(startsWith(SEARCH)))
                .andRespond(withException(new SocketTimeoutException("Read timed out")));
        server.expect(once(), requestTo(startsWith(SEARCH)))
                .andExpect(param("q", "برقة"))
                .andRespond(withSuccess("[" + BURQA_NABLUS + "]", MediaType.APPLICATION_JSON));

        assertThat(provider.geocode("برقة", "نابلس")).isPresent();
        server.verify();
    }

    @Test
    void serverErrorIsRetriedOnceThenReported() {
        expectGovernorate();
        server.expect(once(), requestTo(startsWith(SEARCH)))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        server.expect(once(), requestTo(startsWith(SEARCH)))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThatThrownBy(() -> provider.geocode("برقة", "نابلس"))
                .isInstanceOf(org.springframework.web.client.HttpServerErrorException.class);
        server.verify();
    }

    @Test
    void tooManyRequestsIsNotRetried() {
        // Retrying a 429 would make the rate-limit problem worse
        server.expect(once(), requestTo(startsWith(SEARCH)))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        assertThatThrownBy(() -> provider.geocode("برقة", "نابلس"))
                .isInstanceOf(HttpClientErrorException.TooManyRequests.class);
        server.verify();
    }

    @Test
    void readTimeoutStopsWaitingForASilentServer() throws IOException {
        // A local server that accepts the connection but never answers
        try (ServerSocket silent = new ServerSocket(0)) {
            Thread acceptor = Thread.ofVirtual().start(() -> {
                try (Socket ignored = silent.accept()) {
                    Thread.sleep(10_000);
                } catch (Exception ignoredException) {
                    // test finished
                }
            });

            RestClient client = NominatimGeocodingProvider.createClient(
                    "http://localhost:" + silent.getLocalPort(),
                    Duration.ofSeconds(2),
                    Duration.ofMillis(300));
            NominatimGeocodingProvider direct = new NominatimGeocodingProvider(noWaitRateLimiter(), client);

            long start = System.nanoTime();
            assertThatThrownBy(() -> direct.findGovernorate("نابلس"))
                    .isInstanceOf(ResourceAccessException.class);
            long elapsedMs = (System.nanoTime() - start) / 1_000_000;

            assertThat(elapsedMs).isLessThan(3_000);
            acceptor.interrupt();
        }
    }
}
