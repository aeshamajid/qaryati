package com.qaryati.population;

import com.qaryati.content.ContentAuditor;
import com.qaryati.content.VillageGuard;
import com.qaryati.source.Source;
import com.qaryati.source.SourceRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Year;
import java.util.List;

@Service
public class PopulationRecordService {

    static final String AUDIT_TYPE = "POPULATION_RECORD";

    private final PopulationRecordRepository repository;
    private final SourceRepository sourceRepository;
    private final VillageGuard villageGuard;
    private final ContentAuditor auditor;

    public PopulationRecordService(PopulationRecordRepository repository,
                                   SourceRepository sourceRepository,
                                   VillageGuard villageGuard,
                                   ContentAuditor auditor) {
        this.repository = repository;
        this.sourceRepository = sourceRepository;
        this.villageGuard = villageGuard;
        this.auditor = auditor;
    }

    @Transactional(readOnly = true)
    public List<PopulationRecordResponse> getHistory(Long villageId) {
        villageGuard.requireExists(villageId);
        return repository.findByVillageIdOrderByReferenceYearAsc(villageId)
                .stream()
                .map(PopulationRecordResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PopulationRecordResponse getById(Long villageId, Long id) {
        return PopulationRecordResponse.from(findRecord(villageId, id));
    }

    @Transactional
    public PopulationRecordResponse create(Long villageId, PopulationRecordRequest request) {
        villageGuard.requireExists(villageId);
        validateYear(request.referenceYear());
        Source source = findSource(request.sourceId());

        if (repository.existsByVillageIdAndReferenceYearAndRecordTypeAndSourceId(
                villageId, request.referenceYear(), request.recordType(), request.sourceId())) {
            throw duplicate();
        }

        PopulationRecord record = new PopulationRecord();
        record.setVillageId(villageId);
        apply(record, request, source);

        PopulationRecordResponse created = PopulationRecordResponse.from(saveOrConflict(record));
        auditor.created(AUDIT_TYPE, created.id(), created);
        return created;
    }

    @Transactional
    public PopulationRecordResponse update(Long villageId, Long id, PopulationRecordRequest request) {
        PopulationRecord record = findRecord(villageId, id);
        validateYear(request.referenceYear());
        Source source = findSource(request.sourceId());

        if (repository.existsByVillageIdAndReferenceYearAndRecordTypeAndSourceIdAndIdNot(
                villageId, request.referenceYear(), request.recordType(), request.sourceId(), id)) {
            throw duplicate();
        }

        PopulationRecordResponse before = PopulationRecordResponse.from(record);
        apply(record, request, source);
        record.markPendingReview();

        PopulationRecordResponse after = PopulationRecordResponse.from(saveOrConflict(record));
        auditor.updated(AUDIT_TYPE, id, before, after);
        return after;
    }

    @Transactional
    public void delete(Long villageId, Long id) {
        PopulationRecord record = findRecord(villageId, id);
        PopulationRecordResponse before = PopulationRecordResponse.from(record);
        repository.delete(record);
        auditor.deleted(AUDIT_TYPE, id, before);
    }

    private void apply(PopulationRecord record, PopulationRecordRequest request, Source source) {
        record.setReferenceYear(request.referenceYear());
        record.setPopulationCount(request.populationCount());
        record.setRecordType(request.recordType());
        record.setSource(source);
    }

    /**
     * The service check above handles the normal case, but two concurrent requests can both pass it.
     * The database unique constraint (V30) is the final guard, so its violation is reported as 409.
     */
    private PopulationRecord saveOrConflict(PopulationRecord record) {
        try {
            return repository.saveAndFlush(record);
        } catch (DataIntegrityViolationException ex) {
            throw duplicate();
        }
    }

    private PopulationRecord findRecord(Long villageId, Long id) {
        return repository.findByIdAndVillageId(id, villageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Population record " + id + " not found for village " + villageId));
    }

    private Source findSource(Long sourceId) {
        return sourceRepository.findById(sourceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Source not found with id: " + sourceId));
    }

    private void validateYear(Integer year) {
        if (year > Year.now().getValue()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "referenceYear cannot be in the future");
        }
    }

    private ResponseStatusException duplicate() {
        return new ResponseStatusException(HttpStatus.CONFLICT,
                "A record with the same village, year, type and source already exists");
    }
}