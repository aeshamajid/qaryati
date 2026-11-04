
package com.qaryati.villagename;

import com.qaryati.village.Village;
import com.qaryati.village.VillageRepository;
import com.qaryati.source.SourceRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class VillageNameService {

    private final VillageNameRepository villageNameRepository;
    private final VillageRepository villageRepository;
    private final SourceRepository sourceRepository;

    public VillageNameService(
            VillageNameRepository villageNameRepository,
            VillageRepository villageRepository,
            SourceRepository sourceRepository) {

        this.villageNameRepository = villageNameRepository;
        this.villageRepository = villageRepository;
        this.sourceRepository = sourceRepository;
    }

    // GET all names for a village
    @Transactional(readOnly = true)
    public List<VillageNameResponse> getNamesByVillageId(Long villageId) {

        if (!villageRepository.existsById(villageId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Village not found"
            );
        }

        return villageNameRepository.findByVillageId(villageId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // POST - Add a name to a village
    @Transactional
    public VillageNameResponse createVillageName(VillageNameRequest request) {

        Village village = villageRepository.findById(request.villageId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Village not found"
                ));

        if (request.sourceId() != null &&
                !sourceRepository.existsById(request.sourceId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Source not found"
            );
        }

        VillageName villageName = new VillageName();
        villageName.setVillage(village);
        villageName.setName(request.name());
        villageName.setNameType(request.nameType());
        villageName.setSourceId(request.sourceId());
        villageName.setVerificationStatus("PENDING");

        VillageName saved = villageNameRepository.saveAndFlush(villageName);

        return toResponse(saved);
    }

    // Convert entity to response DTO
    private VillageNameResponse toResponse(VillageName villageName) {
        return new VillageNameResponse(
                villageName.getId(),
                villageName.getVillage().getId(),
                villageName.getName(),
                villageName.getNameType(),
                villageName.getSourceId(),
                villageName.getVerificationStatus()
        );
    }
}
