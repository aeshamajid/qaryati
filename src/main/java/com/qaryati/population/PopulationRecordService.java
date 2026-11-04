package com.qaryati.population;

import com.qaryati.source.Source;
import com.qaryati.source.SourceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Year;
import java.util.List;

@Service
public class PopulationRecordService {

    private final PopulationRecordRepository repository;
    private final SourceRepository sourceRepository;

    public PopulationRecordService(PopulationRecordRepository repository,
                                   SourceRepository sourceRepository) {
        this.repository = repository;
        this.sourceRepository = sourceRepository;
    }

    @Transactional(readOnly = true)
    public List<PopulationRecordResponse> getHistory(Long villageId) {
        requireVillage(villageId);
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
        requireVillage(villageId);
        validateYear(request.referenceYear());
        Source source = findSource(request.sourceId());

        if (repository.existsByVillageIdAndReferenceYearAndRecordTypeAndSourceId(
                villageId, request.referenceYear(), request.recordType(), request.sourceId())) {
            throw duplicate();
        }

        PopulationRecord record = new PopulationRecord();
        record.setVillageId(villageId);
        apply(record, request, source);
        return PopulationRecordResponse.from(repository.save(record));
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

        apply(record, request, source);
        // An edited record must be reviewed again
        record.setVerificationStatus("PENDING");
        return PopulationRecordResponse.from(repository.save(record));
    }

    private void apply(PopulationRecord record, PopulationRecordRequest request, Source source) {
        record.setReferenceYear(request.referenceYear());
        record.setPopulationCount(request.populationCount());
        record.setRecordType(request.recordType());
        record.setSource(source);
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

    private void requireVillage(Long villageId) {
        if (!repository.villageExists(villageId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Village not found with id: " + villageId);
        }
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