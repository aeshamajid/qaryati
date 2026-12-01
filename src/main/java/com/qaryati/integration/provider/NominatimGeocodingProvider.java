
package com.qaryati.integration.provider;

import com.qaryati.integration.GeocodingProvider;
import com.qaryati.integration.GeocodingResult;
import com.qaryati.integration.NominatimRateLimiter;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Geocodes Palestinian villages with Nominatim (OpenStreetMap).
 *
 * <p>Village names repeat across governorates (for example برقة exists in Nablus
 * and in Ramallah), and Nominatim does not return the governorate in the address
 * of Palestinian villages. The governorate is therefore matched geographically:
 * <ol>
 *   <li>the governorate boundary is looked up once and kept in memory;</li>
 *   <li>the village is searched only inside the governorate's bounding box;</li>
 *   <li>a result is accepted only if its point lies inside the governorate boundary.</li>
 * </ol>
 * If the governorate cannot be found, no coordinates are returned, because a
 * result from another governorate would be worse than none.
 */
@Component
public class NominatimGeocodingProvider implements GeocodingProvider {

    static final String BASE_URL = "https://nominatim.openstreetmap.org";
    static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(2);
    static final Duration READ_TIMEOUT = Duration.ofSeconds(3);

    private static final Set<String> SETTLEMENT_TYPES =
            Set.of("city", "town", "village", "hamlet");

    /** Governorates are few, but the name comes from user input, so the map is bounded. */
    private static final int MAX_GOVERNORATES = 100;

    private static final ParameterizedTypeReference<List<Map<String, Object>>> RESULTS =
            new ParameterizedTypeReference<>() {};

    private final RestClient restClient;
    private final NominatimRateLimiter rateLimiter;
    private final Map<String, GovernorateArea> governorates = new ConcurrentHashMap<>();

    @Autowired
    public NominatimGeocodingProvider(NominatimRateLimiter rateLimiter) {
        this(rateLimiter, createClient(BASE_URL, CONNECT_TIMEOUT, READ_TIMEOUT));
    }

    NominatimGeocodingProvider(NominatimRateLimiter rateLimiter, RestClient restClient) {
        this.rateLimiter = rateLimiter;
        this.restClient = restClient;
    }

    static RestClient createClient(String baseUrl, Duration connectTimeout, Duration readTimeout) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);

        requestFactory.setReadTimeout(readTimeout);

        return RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl(baseUrl)
                .defaultHeader(
                        "User-Agent",
                        "Qaryati/1.0 (University Project)"
                )
                .build();
    }

    @Override
    @Cacheable(
            cacheNames = "geocoding",
            key = "#villageName + ':' + #governorateName",
            // "not found" is not cached, so a lookup can succeed once OpenStreetMap is corrected
            unless = "#result == null"
    )
    @Retryable(
            includes = {ResourceAccessException.class, HttpServerErrorException.class},
            maxRetries = 1,
            delay = 1100
    )
    public Optional<GeocodingResult> geocode(
            String villageName,
            String governorateName
    ) {
        Optional<GovernorateArea> governorate = findGovernorate(governorateName);
        if (governorate.isEmpty()) {
            return Optional.empty();
        }
        GovernorateArea area = governorate.get();

        rateLimiter.acquire();

        List<Map<String, Object>> results = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/search")
                        .queryParam("q", villageName)
                        .queryParam("countrycodes", "ps")
                        .queryParam("addressdetails", 1)
                        .queryParam("format", "jsonv2")
                        .queryParam("limit", 10)
                        .queryParam("viewbox", area.viewbox())
                        .queryParam("bounded", 1)
                        .build()
                )
                .retrieve()
                .body(RESULTS);

        if (results == null) {
            return Optional.empty();
        }

        for (Map<String, Object> location : results) {
            if (!isPalestinianSettlement(location)) {
                continue;
            }

            double latitude = Double.parseDouble(location.get("lat").toString());
            double longitude = Double.parseDouble(location.get("lon").toString());

            // The viewbox is a rectangle that overlaps neighbouring governorates
            if (area.contains(latitude, longitude)) {
                return Optional.of(new GeocodingResult(latitude, longitude));
            }
        }

        return Optional.empty();
    }

    private static boolean isPalestinianSettlement(Map<String, Object> location) {
        return "place".equals(location.get("category"))
                && SETTLEMENT_TYPES.contains(String.valueOf(location.get("type")))
                && location.get("address") instanceof Map<?, ?> address
                && "ps".equals(address.get("country_code"))
                && location.get("lat") != null
                && location.get("lon") != null;
    }

    /** Looks up the governorate boundary once; later calls use the stored area. */
    Optional<GovernorateArea> findGovernorate(String governorateName) {
        GovernorateArea known = governorates.get(governorateName);
        if (known != null) {
            return Optional.of(known);
        }

        rateLimiter.acquire();

        List<Map<String, Object>> results = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/search")
                        .queryParam("q", governorateQuery(governorateName))
                        .queryParam("countrycodes", "ps")
                        .queryParam("format", "jsonv2")
                        .queryParam("limit", 5)
                        .queryParam("polygon_geojson", 1)
                        // simplifies the boundary to about 50 m, which is enough for villages
                        .queryParam("polygon_threshold", 0.0005)
                        .build()
                )
                .retrieve()
                .body(RESULTS);

        if (results == null) {
            return Optional.empty();
        }

        Optional<GovernorateArea> area = results.stream()
                .filter(result -> "boundary".equals(result.get("category")))
                .findFirst()
                .map(GovernorateArea::fromNominatim);

        area.ifPresent(found -> {
            if (governorates.size() >= MAX_GOVERNORATES) {
                governorates.clear();
            }
            governorates.put(governorateName, found);
        });

        return area;
    }

    /**
     * "نابلس" alone matches the city, so the governorate is searched as
     * "محافظة نابلس" (or "Nablus Governorate" for Latin names).
     */
    static String governorateQuery(String governorateName) {
        String name = governorateName.trim();
        boolean arabic = name.codePoints()
                .anyMatch(c -> Character.UnicodeScript.of(c) == Character.UnicodeScript.ARABIC);

        if (arabic) {
            return name.startsWith("محافظة") ? name : "محافظة " + name;
        }
        return name.toLowerCase(java.util.Locale.ROOT).contains("governorate")
                ? name
                : name + " Governorate";
    }
}
