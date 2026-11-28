
package com.qaryati.integration;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Geocoding is only needed when entering village coordinates, so it is
 * limited to the roles that can write content. This also protects the
 * shared Nominatim quota (one request per second) from anonymous use.
 */
@RestController
@RequestMapping("/api/v1/geocoding")
@PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
public class GeocodingController {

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

        GeocodingResult result = geocodingService.geocode(
                villageName.trim(),
                governorateName.trim()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Location not found"
        ));

        return ResponseEntity.ok(result);
    }
}
