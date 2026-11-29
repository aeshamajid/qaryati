
package com.qaryati.integration.provider;

import com.qaryati.integration.GeocodingProvider;
import com.qaryati.integration.GeocodingResult;
import com.qaryati.integration.NominatimRateLimiter;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class NominatimGeocodingProvider implements GeocodingProvider {

    private final RestClient restClient;
    private final NominatimRateLimiter rateLimiter;

    public NominatimGeocodingProvider(
            NominatimRateLimiter rateLimiter
    ) {
        this.rateLimiter = rateLimiter;

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);

        requestFactory.setReadTimeout(Duration.ofSeconds(3));

        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl("https://nominatim.openstreetmap.org")
                .defaultHeader(
                        "User-Agent",
                        "Qaryati/1.0 (University Project)"
                )
                .build();
    }

    @Override
    @Cacheable(
            cacheNames = "geocoding",
            key = "#villageName + ':' + #governorateName"
    )
    @Retryable(
            includes = ResourceAccessException.class,
            maxRetries = 1,
            delay = 1100
    )
    public Optional<GeocodingResult> geocode(
            String villageName,
            String governorateName
    ) {

        rateLimiter.acquire();

        List<Map<String, Object>> results = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/search")
                        .queryParam("q", villageName)
                        .queryParam("countrycodes", "ps")
                        .queryParam("addressdetails", 1)
                        .queryParam("format", "jsonv2")
                        .queryParam("limit", 10)
                        .build()
                )
                .retrieve()
                .body(
                        new ParameterizedTypeReference<
                                List<Map<String, Object>>
                                >() {}
                );

        if (results == null || results.isEmpty()) {
            return Optional.empty();
        }

        for (Map<String, Object> location : results) {

            String category = (String) location.get("category");
            String type = (String) location.get("type");
            String displayName = (String) location.get("display_name");

            if ("place".equals(category)
                    && ("village".equals(type)
                    || "town".equals(type)
                    || "hamlet".equals(type))
                    && location.get("address") instanceof Map<?, ?> address
                    && "ps".equals(address.get("country_code"))) {
                double latitude = Double.parseDouble(
                        location.get("lat").toString()
                );

                double longitude = Double.parseDouble(
                        location.get("lon").toString()
                );

                return Optional.of(
                        new GeocodingResult(latitude, longitude)
                );
            }
        }

        return Optional.empty();
    }
}
