
package com.qaryati.village;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class VillageService {

    private final VillageRepository villageRepository;

    public VillageService(VillageRepository villageRepository) {
        this.villageRepository = villageRepository;
    }

    @Transactional(readOnly = true)
    public List<VillageResponse> getAllVillages() {
        return villageRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public VillageResponse getVillageById(Long id) {
        Village village = villageRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Village not found"
                ));

        return toResponse(village);
    }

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
