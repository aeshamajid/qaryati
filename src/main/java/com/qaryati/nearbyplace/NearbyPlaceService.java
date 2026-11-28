
package com.qaryati.nearbyplace;

import com.qaryati.village.Village;
import com.qaryati.village.VillageRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class NearbyPlaceService {

    private final NearbyPlaceRepository nearbyPlaceRepository;
    private final VillageRepository villageRepository;
    private final org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    public NearbyPlaceService(
            NearbyPlaceRepository nearbyPlaceRepository,
            VillageRepository villageRepository,
            org.springframework.jdbc.core.JdbcTemplate jdbcTemplate
    ) {
        this.nearbyPlaceRepository = nearbyPlaceRepository;
        this.villageRepository = villageRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<NearbyPlaceResponse> getNearbyPlacesByVillageId(Long villageId) {

        if (!villageRepository.existsById(villageId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Village not found"
            );
        }

        return nearbyPlaceRepository.findByVillageId(villageId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public NearbyPlaceResponse createNearbyPlace(@Valid NearbyPlaceRequest request) {

        Village village = villageRepository.findById(request.villageId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Village not found"
                ));

        Village nearbyVillage = null;

        if (request.nearbyVillageId() != null) {

            if (request.nearbyVillageId().equals(request.villageId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "A village cannot be nearby itself"
                );
            }

            nearbyVillage = villageRepository.findById(request.nearbyVillageId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Nearby village not found"
                    ));
        }

        Integer sourceCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sources WHERE id = ?",
                Integer.class,
                request.sourceId()
        );

        if (sourceCount == null || sourceCount == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Source not found"
            );
        }

        if (request.distanceKm() != null
                && request.distanceKm().signum() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Distance cannot be negative"
            );
        }

        NearbyPlace nearbyPlace = new NearbyPlace();

        nearbyPlace.setVillage(village);
        nearbyPlace.setNearbyVillage(nearbyVillage);
        nearbyPlace.setPlaceName(request.placeName());
        nearbyPlace.setPlaceType(request.placeType());
        nearbyPlace.setDirection(request.direction());
        nearbyPlace.setDistanceKm(request.distanceKm());
        nearbyPlace.setSourceId(request.sourceId());
        nearbyPlace.setVerificationStatus("PENDING");

        NearbyPlace saved = nearbyPlaceRepository.save(nearbyPlace);

        return toResponse(saved);
    }

    private NearbyPlaceResponse toResponse(NearbyPlace nearbyPlace) {

        return new NearbyPlaceResponse(
                nearbyPlace.getId(),
                nearbyPlace.getVillage().getId(),
                nearbyPlace.getNearbyVillage() == null
                        ? null
                        : nearbyPlace.getNearbyVillage().getId(),
                nearbyPlace.getPlaceName(),
                nearbyPlace.getPlaceType(),
                nearbyPlace.getDirection(),
                nearbyPlace.getDistanceKm(),
                nearbyPlace.getSourceId(),
                nearbyPlace.getVerificationStatus()
        );
    }
}
