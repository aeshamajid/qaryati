
package com.qaryati.nearbyplace;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/nearby-places")
public class NearbyPlaceController {

    private final NearbyPlaceService nearbyPlaceService;

    public NearbyPlaceController(NearbyPlaceService nearbyPlaceService) {
        this.nearbyPlaceService = nearbyPlaceService;
    }

    @GetMapping("/village/{villageId}")
    public List<NearbyPlaceResponse> getNearbyPlaces(
            @PathVariable Long villageId
    ) {
        return nearbyPlaceService.getNearbyPlacesByVillageId(villageId);
    }

    @PostMapping
    public ResponseEntity<NearbyPlaceResponse> createNearbyPlace(
            @Valid @RequestBody NearbyPlaceRequest request
    ) {
        NearbyPlaceResponse response =
                nearbyPlaceService.createNearbyPlace(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
