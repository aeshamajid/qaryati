package com.qaryati.integration.provider;

import com.qaryati.integration.NominatimRateLimiter;
import org.springframework.test.web.client.RequestMatcher;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

/** Shared fixtures for the Nominatim tests. All responses are fake; nothing calls the internet. */
final class NominatimTestSupport {

    private NominatimTestSupport() {
    }

    /** No waiting between calls in tests. */
    static NominatimRateLimiter noWaitRateLimiter() {
        return new NominatimRateLimiter() {
            @Override
            public synchronized void acquire() {
            }
        };
    }

    /** Matches a decoded query parameter (MockMvc matchers compare the encoded form). */
    static RequestMatcher param(String name, String expected) {
        return request -> {
            String query = request.getURI().getRawQuery();
            String actual = Arrays.stream(query.split("&"))
                    .map(pair -> pair.split("=", 2))
                    .filter(pair -> URLDecoder.decode(pair[0], StandardCharsets.UTF_8).equals(name))
                    .map(pair -> pair.length > 1 ? URLDecoder.decode(pair[1], StandardCharsets.UTF_8) : "")
                    .findFirst()
                    .orElse(null);
            assertThat(actual).as("query parameter " + name).isEqualTo(expected);
        };
    }

    /** A governorate shaped like a simple square around Nablus (lat 32.05-32.33, lon 35.13-35.48). */
    static final String NABLUS_GOVERNORATE = """
            [{"category":"boundary","type":"administrative","name":"محافظة نابلس",
              "boundingbox":["32.05","32.33","35.13","35.48"],
              "geojson":{"type":"Polygon","coordinates":[[[35.13,32.05],[35.48,32.05],[35.48,32.33],[35.13,32.33],[35.13,32.05]]]}}]
            """;

    /** Real Nominatim coordinates of the two villages called برقة. */
    static final String BURQA_RAMALLAH = """
            {"category":"place","type":"village","lat":"31.8952589","lon":"35.2532469",
             "address":{"village":"برقة","county":"منطقة ب","region":"الضفة الغربية","country_code":"ps"}}
            """;

    static final String BURQA_NABLUS = """
            {"category":"place","type":"village","lat":"32.2988882","lon":"35.1952164",
             "address":{"village":"برقة","county":"منطقة ب","region":"الضفة الغربية","country_code":"ps"}}
            """;

    /** What Nominatim returns for عصيرة الشمالية: a road, not the village. */
    static final String ASIRA_ROAD = """
            [{"category":"highway","type":"tertiary","lat":"32.2728616","lon":"35.2974836",
              "address":{"road":"عصيرة الشمالية","village":"طلوزه","country_code":"ps"}}]
            """;
}
