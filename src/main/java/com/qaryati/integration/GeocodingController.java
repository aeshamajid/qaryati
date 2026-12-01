
package com.qaryati.integration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

/**
 * Geocoding is only needed when entering village coordinates, so it is
 * limited to the roles that can write content. This also protects the
 * shared Nominatim quota (one request per second) from anonymous use.
 */
@RestController
@RequestMapping("/api/v1/geocoding")
@PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
public class GeocodingController {

    private static final Logger log = LoggerFactory.getLogger(GeocodingController.class);

    private final GeocodingService geocodingService;

    public GeocodingController(GeocodingService geocodingService) {
        this.geocodingService = geocodingService;
    }

    @GetMapping
    public ResponseEntity<GeocodingResult> geocode(
            @RequestParam String villageName,
            @RequestParam String governorateName
    ) {

        if (villageName.isBlank() || governorateName.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Village name and governorate name are required"
            );
        }

        Optional<GeocodingResult> found;
        try {
            found = geocodingService.geocode(
                    villageName.trim(),
                    governorateName.trim()
            );
        } catch (RestClientException e) {
            // Timeout, connection failure or an error status from Nominatim (after the retry)
            log.warn("Geocoding provider failed for '{}' / '{}': {}",
                    villageName.trim(), governorateName.trim(), e.getMessage());
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Geocoding service is temporarily unavailable"
            );
        }

        GeocodingResult result = found.orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Location not found"
        ));

        return ResponseEntity.ok(result);
    }
}
