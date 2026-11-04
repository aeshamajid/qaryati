
package com.qaryati.village;

import com.qaryati.governorate.Governorate;
import com.qaryati.governorate.GovernorateRepository;
import com.qaryati.source.SourceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class VillageService {

    private final VillageRepository villageRepository;
    private final GovernorateRepository governorateRepository;
    private final SourceRepository sourceRepository;

    public VillageService(
            VillageRepository villageRepository,
            GovernorateRepository governorateRepository,
            SourceRepository sourceRepository) {
        this.villageRepository = villageRepository;
        this.governorateRepository = governorateRepository;
        this.sourceRepository = sourceRepository;
    }

    // GET all villages
    @Transactional(readOnly = true)
    public List<VillageResponse> getAllVillages() {
        return villageRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // GET village by ID
    @Transactional(readOnly = true)
    public VillageResponse getVillageById(Long id) {
        Village village = villageRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Village not found"
                ));

        return toResponse(village);
    }

    // POST - Create a new village
    @Transactional
    public VillageResponse createVillage(VillageRequest request) {

        Governorate governorate = governorateRepository
                .findById(request.governorateId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Governorate not found"
                ));

        validateSource(request.identitySourceId());
        validateSource(request.nameOriginSourceId());
        validateSource(request.administrativeSourceId());
        validateSource(request.locationSourceId());

        validateCoordinates(request);

        Village village = new Village();
        applyRequest(village, request, governorate);
        village.setVerificationStatus("PENDING");

        Village savedVillage = villageRepository.saveAndFlush(village);
        return toResponse(savedVillage);
    }

    // PUT - Update an existing village
    @Transactional
    public VillageResponse updateVillage(Long id, VillageRequest request) {

        Village village = villageRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Village not found"
                ));

        Governorate governorate = governorateRepository
                .findById(request.governorateId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Governorate not found"
                ));

        validateSource(request.identitySourceId());
        validateSource(request.nameOriginSourceId());
        validateSource(request.administrativeSourceId());
        validateSource(request.locationSourceId());

        validateCoordinates(request);

        applyRequest(village, request, governorate);
        village.setUpdatedAt(LocalDateTime.now());

        Village savedVillage = villageRepository.saveAndFlush(village);
        return toResponse(savedVillage);
    }

    // Check if a source exists
    private void validateSource(Long sourceId) {
        if (sourceId != null && !sourceRepository.existsById(sourceId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Source not found: " + sourceId
            );
        }
    }

    // Latitude and longitude must be provided together
    private void validateCoordinates(VillageRequest request) {
        if ((request.latitude() == null) != (request.longitude() == null)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Latitude and longitude must be provided together"
            );
        }
    }

    // Copy request data to the village entity
    private void applyRequest(
            Village village,
            VillageRequest request,
            Governorate governorate) {

        village.setGovernorate(governorate);
        village.setNameAr(request.nameAr());
        village.setNameEn(request.nameEn());
        village.setNameOrigin(request.nameOrigin());
        village.setIdentitySourceId(request.identitySourceId());
        village.setNameOriginSourceId(request.nameOriginSourceId());
        village.setLocalAuthority(request.localAuthority());
        village.setAdministrativeSourceId(request.administrativeSourceId());
        village.setLatitude(request.latitude());
        village.setLongitude(request.longitude());
        village.setLocationDescription(request.locationDescription());
        village.setLocationSourceId(request.locationSourceId());
    }

    // Convert Village entity to response DTO
    private VillageResponse toResponse(Village village) {
        return new VillageResponse(
                village.getId(),
                village.getGovernorate().getId(),
                village.getNameAr(),
                village.getNameEn(),
                village.getNameOrigin(),
                village.getIdentitySourceId(),
                village.getNameOriginSourceId(),
                village.getLocalAuthority(),
                village.getAdministrativeSourceId(),
                village.getLatitude(),
                village.getLongitude(),
                village.getLocationDescription(),
                village.getLocationSourceId(),
                village.getVerificationStatus(),
                village.getCreatedAt(),
                village.getUpdatedAt()
        );
    }
}
