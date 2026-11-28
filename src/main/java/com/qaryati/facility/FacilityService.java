package com.qaryati.facility;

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
public class FacilityService {

    static final String AUDIT_TYPE = "FACILITY";

    private final FacilityRepository repository;
    private final SourceRepository sourceRepository;
    private final VillageGuard villageGuard;
    private final ContentAuditor auditor;

    public FacilityService(FacilityRepository repository,
                           SourceRepository sourceRepository,
                           VillageGuard villageGuard,
                           ContentAuditor auditor) {
        this.repository = repository;
        this.sourceRepository = sourceRepository;
        this.villageGuard = villageGuard;
        this.auditor = auditor;
    }

    /** Lists the village facilities alphabetically, optionally filtered by type. */
    @Transactional(readOnly = true)
    public List<FacilityResponse> list(Long villageId, FacilityType type) {
        villageGuard.requireExists(villageId);
        List<Facility> facilities = (type == null)
                ? repository.findByVillageIdOrderByNameAsc(villageId)
                : repository.findByVillageIdAndFacilityTypeOrderByNameAsc(villageId, type);
        return facilities.stream().map(FacilityResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public FacilityResponse getById(Long villageId, Long id) {
        return FacilityResponse.from(findFacility(villageId, id));
    }

    @Transactional
    public FacilityResponse create(Long villageId, FacilityRequest request) {
        villageGuard.requireExists(villageId);
        Source source = findSource(request.sourceId());

        Facility facility = new Facility();
        facility.setVillageId(villageId);
        apply(facility, request, source);

        Facility saved = repository.save(facility);
        FacilityResponse created = FacilityResponse.from(saved);
        auditor.created(AUDIT_TYPE, saved.getId(), created);
        return created;
    }

    @Transactional
    public FacilityResponse update(Long villageId, Long id, FacilityRequest request) {
        Facility facility = findFacility(villageId, id);
        Source source = findSource(request.sourceId());

        FacilityResponse before = FacilityResponse.from(facility);
        apply(facility, request, source);
        facility.markPendingReview();

        FacilityResponse after = FacilityResponse.from(repository.save(facility));
        auditor.updated(AUDIT_TYPE, id, before, after);
        return after;
    }

    @Transactional
    public void delete(Long villageId, Long id) {
        Facility facility = findFacility(villageId, id);
        FacilityResponse before = FacilityResponse.from(facility);
        repository.delete(facility);
        auditor.deleted(AUDIT_TYPE, id, before);
    }

    private void apply(Facility facility, FacilityRequest request, Source source) {
        facility.setName(request.name().trim());
        facility.setFacilityType(request.facilityType());
        facility.setDescription(blankToNull(request.description()));
        facility.setSource(source);
    }

    /** Stores empty optional text as NULL instead of an empty string. */
    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private Facility findFacility(Long villageId, Long id) {
        return repository.findByIdAndVillageId(id, villageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Facility " + id + " not found for village " + villageId));
    }

    private Source findSource(Long sourceId) {
        return sourceRepository.findById(sourceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Source not found with id: " + sourceId));
    }
}