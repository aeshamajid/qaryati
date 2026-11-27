package com.qaryati.economy;

import com.qaryati.content.VillageGuard;
import com.qaryati.source.Source;
import com.qaryati.source.SourceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class EconomicActivityService {

    private final EconomicActivityRepository repository;
    private final SourceRepository sourceRepository;
    private final VillageGuard villageGuard;

    public EconomicActivityService(EconomicActivityRepository repository,
                                   SourceRepository sourceRepository,
                                   VillageGuard villageGuard) {
        this.repository = repository;
        this.sourceRepository = sourceRepository;
        this.villageGuard = villageGuard;
    }

    /** Lists the village economic activities alphabetically, optionally filtered by type. */
    @Transactional(readOnly = true)
    public List<EconomicActivityResponse> list(Long villageId, ActivityType type) {
        villageGuard.requireExists(villageId);
        List<EconomicActivity> activities = (type == null)
                ? repository.findByVillageIdOrderByNameAsc(villageId)
                : repository.findByVillageIdAndActivityTypeOrderByNameAsc(villageId, type);
        return activities.stream().map(EconomicActivityResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public EconomicActivityResponse getById(Long villageId, Long id) {
        return EconomicActivityResponse.from(findActivity(villageId, id));
    }

    @Transactional
    public EconomicActivityResponse create(Long villageId, EconomicActivityRequest request) {
        villageGuard.requireExists(villageId);
        Source source = findSource(request.sourceId());

        EconomicActivity activity = new EconomicActivity();
        activity.setVillageId(villageId);
        apply(activity, request, source);
        return EconomicActivityResponse.from(repository.save(activity));
    }

    @Transactional
    public EconomicActivityResponse update(Long villageId, Long id, EconomicActivityRequest request) {
        EconomicActivity activity = findActivity(villageId, id);
        Source source = findSource(request.sourceId());

        apply(activity, request, source);
        activity.markPendingReview();
        return EconomicActivityResponse.from(repository.save(activity));
    }

    @Transactional
    public void delete(Long villageId, Long id) {
        repository.delete(findActivity(villageId, id));
    }

    private void apply(EconomicActivity activity, EconomicActivityRequest request, Source source) {
        activity.setName(request.name().trim());
        activity.setActivityType(request.activityType());
        activity.setDescription(blankToNull(request.description()));
        activity.setSource(source);
    }

    /** Stores empty optional text as NULL instead of an empty string. */
    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private EconomicActivity findActivity(Long villageId, Long id) {
        return repository.findByIdAndVillageId(id, villageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Economic activity " + id + " not found for village " + villageId));
    }

    private Source findSource(Long sourceId) {
        return sourceRepository.findById(sourceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Source not found with id: " + sourceId));
    }
}