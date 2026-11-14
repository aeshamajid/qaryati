package com.qaryati.integration;

import java.util.Optional;

public interface GeocodingProvider {

    Optional<GeocodingResult> geocode(
            String villageName,
            String governorateName
    );
}