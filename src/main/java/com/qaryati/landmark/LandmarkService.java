package com.qaryati.landmark;

import com.qaryati.content.ContentAuditor;
import com.qaryati.content.VillageGuard;
import com.qaryati.source.Source;
import com.qaryati.source.SourceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class LandmarkService {

    static final String AUDIT_TYPE = "LANDMARK";

    private final LandmarkRepository repository;
    private final SourceRepository sourceRepository;
    private final VillageGuard villageGuard;
    private final ContentAuditor auditor;

    public LandmarkService(LandmarkRepository repository,
                           SourceRepository sourceRepository,
                           VillageGuard villageGuard,
                           ContentAuditor auditor) {
        this.repository = repository;
        this.sourceRepository = sourceRepository;
        this.villageGuard = villageGuard;
        this.auditor = auditor;
    }

    /** Lists the village landmarks alphabetically, optionally filtered by type. */
    @Transactional(readOnly = true)
    public List<LandmarkResponse> list(Long villageId, LandmarkType type) {
        villageGuard.requireExists(villageId);
        List<Landmark> landmarks = (type == null)
                ? repository.findByVillageIdOrderByNameAsc(villageId)
                : repository.findByVillageIdAndLandmarkTypeOrderByNameAsc(villageId, type);
        return landmarks.stream().map(LandmarkResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public LandmarkResponse getById(Long villageId, Long id) {
        return LandmarkResponse.from(findLandmark(villageId, id));
    }

    @Transactional
    public LandmarkResponse create(Long villageId, LandmarkRequest request) {
        villageGuard.requireExists(villageId);
        validateCoordinates(request);
        Source source = findSource(request.sourceId());

        Landmark landmark = new Landmark();
        landmark.setVillageId(villageId);
        apply(landmark, request, source);

        Landmark saved = repository.save(landmark);
        LandmarkResponse created = LandmarkResponse.from(saved);
        auditor.created(AUDIT_TYPE, saved.getId(), created);
        return created;
    }

    @Transactional
    public LandmarkResponse update(Long villageId, Long id, LandmarkRequest request) {
        Landmark landmark = findLandmark(villageId, id);
        validateCoordinates(request);
        Source source = findSource(request.sourceId());

        LandmarkResponse before = LandmarkResponse.from(landmark);
        apply(landmark, request, source);
        landmark.markPendingReview();

        LandmarkResponse after = LandmarkResponse.from(repository.save(landmark));
        auditor.updated(AUDIT_TYPE, id, before, after);
        return after;
    }

    @Transactional
    public void delete(Long villageId, Long id) {
        Landmark landmark = findLandmark(villageId, id);
        LandmarkResponse before = LandmarkResponse.from(landmark);
        repository.delete(landmark);
        auditor.deleted(AUDIT_TYPE, id, before);
    }

    private void apply(Landmark landmark, LandmarkRequest request, Source source) {
        landmark.setName(request.name().trim());
        landmark.setLandmarkType(request.landmarkType());
        landmark.setDescription(blankToNull(request.description()));
        landmark.setLatitude(request.latitude());
        landmark.setLongitude(request.longitude());
        landmark.setSource(source);
    }

    /** Mirrors the database rule: coordinates are either both present or both absent. */
    private void validateCoordinates(LandmarkRequest request) {
        if ((request.latitude() == null) != (request.longitude() == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "latitude and longitude must be provided together");
        }
    }

    /** Stores empty optional text as NULL instead of an empty string. */
    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private Landmark findLandmark(Long villageId, Long id) {
        return repository.findByIdAndVillageId(id, villageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Landmark " + id + " not found for village " + villageId));
    }

    private Source findSource(Long sourceId) {
        return sourceRepository.findById(sourceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Source not found with id: " + sourceId));
    }
}