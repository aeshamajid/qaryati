
package com.qaryati.nearbyplace;

import com.qaryati.content.ContentAuditor;
import com.qaryati.village.Village;
import com.qaryati.village.VillageRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class NearbyPlaceService {

    static final String AUDIT_TYPE = "NEARBY_PLACE";

    private final NearbyPlaceRepository nearbyPlaceRepository;
    private final VillageRepository villageRepository;
    private final JdbcTemplate jdbcTemplate;
    private final ContentAuditor auditor;

    public NearbyPlaceService(
            NearbyPlaceRepository nearbyPlaceRepository,
            VillageRepository villageRepository,
            JdbcTemplate jdbcTemplate,
            ContentAuditor auditor
    ) {
        this.nearbyPlaceRepository = nearbyPlaceRepository;
        this.villageRepository = villageRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.auditor = auditor;
    }

    @Transactional(readOnly = true)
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

    @Transactional
    public NearbyPlaceResponse createNearbyPlace(
            @Valid NearbyPlaceRequest request) {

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

        NearbyPlace saved =
                nearbyPlaceRepository.saveAndFlush(nearbyPlace);

        NearbyPlaceResponse created = toResponse(saved);

        auditor.created(AUDIT_TYPE, created.id(), created);

        return created;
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
