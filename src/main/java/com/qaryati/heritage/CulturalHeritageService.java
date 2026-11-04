package com.qaryati.heritage;

import com.qaryati.content.VillageGuard;
import com.qaryati.source.Source;
import com.qaryati.source.SourceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CulturalHeritageService {

    private final CulturalHeritageRepository repository;
    private final SourceRepository sourceRepository;
    private final VillageGuard villageGuard;

    public CulturalHeritageService(CulturalHeritageRepository repository,
                                   SourceRepository sourceRepository,
                                   VillageGuard villageGuard) {
        this.repository = repository;
        this.sourceRepository = sourceRepository;
        this.villageGuard = villageGuard;
    }

    /** Lists the village heritage alphabetically, optionally filtered by type. */
    @Transactional(readOnly = true)
    public List<CulturalHeritageResponse> list(Long villageId, HeritageType type) {
        villageGuard.requireExists(villageId);
        List<CulturalHeritage> items = (type == null)
                ? repository.findByVillageIdOrderByNameAsc(villageId)
                : repository.findByVillageIdAndHeritageTypeOrderByNameAsc(villageId, type);
        return items.stream().map(CulturalHeritageResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CulturalHeritageResponse getById(Long villageId, Long id) {
        return CulturalHeritageResponse.from(findHeritage(villageId, id));
    }

    @Transactional
    public CulturalHeritageResponse create(Long villageId, CulturalHeritageRequest request) {
        villageGuard.requireExists(villageId);
        Source source = findSource(request.sourceId());

        CulturalHeritage heritage = new CulturalHeritage();
        heritage.setVillageId(villageId);
        apply(heritage, request, source);
        return CulturalHeritageResponse.from(repository.save(heritage));
    }

    @Transactional
    public CulturalHeritageResponse update(Long villageId, Long id, CulturalHeritageRequest request) {
        CulturalHeritage heritage = findHeritage(villageId, id);
        Source source = findSource(request.sourceId());

        apply(heritage, request, source);
        heritage.markPendingReview();
        return CulturalHeritageResponse.from(repository.save(heritage));
    }

    @Transactional
    public void delete(Long villageId, Long id) {
        repository.delete(findHeritage(villageId, id));
    }

    private void apply(CulturalHeritage heritage, CulturalHeritageRequest request, Source source) {
        heritage.setName(request.name().trim());
        heritage.setHeritageType(request.heritageType());
        heritage.setDescription(blankToNull(request.description()));
        heritage.setSource(source);
    }

    /** Stores empty optional text as NULL instead of an empty string. */
    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private CulturalHeritage findHeritage(Long villageId, Long id) {
        return repository.findByIdAndVillageId(id, villageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Cultural heritage item " + id + " not found for village " + villageId));
    }

    private Source findSource(Long sourceId) {
        return sourceRepository.findById(sourceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Source not found with id: " + sourceId));
    }
}