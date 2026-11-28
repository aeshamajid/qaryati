
package com.qaryati.integration;

import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class GeocodingService {

    private final GeocodingProvider geocodingProvider;

    public GeocodingService(GeocodingProvider geocodingProvider) {
        this.geocodingProvider = geocodingProvider;
    }

    public Optional<GeocodingResult> geocode(
            String villageName,
            String governorateName
    ) {
        return geocodingProvider.geocode(
                villageName,
                governorateName
        );
    }
}
