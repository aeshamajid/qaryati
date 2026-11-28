package com.qaryati.event;

import com.qaryati.content.ContentAuditor;
import com.qaryati.content.VillageGuard;
import com.qaryati.source.Source;
import com.qaryati.source.SourceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Year;
import java.util.List;

@Service
public class HistoricalEventService {

    static final String AUDIT_TYPE = "HISTORICAL_EVENT";

    private final HistoricalEventRepository repository;
    private final SourceRepository sourceRepository;
    private final VillageGuard villageGuard;
    private final ContentAuditor auditor;

    public HistoricalEventService(HistoricalEventRepository repository,
                                  SourceRepository sourceRepository,
                                  VillageGuard villageGuard,
                                  ContentAuditor auditor) {
        this.repository = repository;
        this.sourceRepository = sourceRepository;
        this.villageGuard = villageGuard;
        this.auditor = auditor;
    }

    @Transactional(readOnly = true)
    public List<HistoricalEventResponse> getTimeline(Long villageId) {
        villageGuard.requireExists(villageId);
        return repository.findTimeline(villageId)
                .stream()
                .map(HistoricalEventResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public HistoricalEventResponse getById(Long villageId, Long id) {
        return HistoricalEventResponse.from(findEvent(villageId, id));
    }

    @Transactional
    public HistoricalEventResponse create(Long villageId, HistoricalEventRequest request) {
        villageGuard.requireExists(villageId);
        validateYear(request.eventYear());
        Source source = findSource(request.sourceId());

        HistoricalEvent event = new HistoricalEvent();
        event.setVillageId(villageId);
        apply(event, request, source);

        HistoricalEvent saved = repository.save(event);
        HistoricalEventResponse created = HistoricalEventResponse.from(saved);
        auditor.created(AUDIT_TYPE, saved.getId(), created);
        return created;
    }

    @Transactional
    public HistoricalEventResponse update(Long villageId, Long id, HistoricalEventRequest request) {
        HistoricalEvent event = findEvent(villageId, id);
        validateYear(request.eventYear());
        Source source = findSource(request.sourceId());

        HistoricalEventResponse before = HistoricalEventResponse.from(event);
        apply(event, request, source);
        event.markPendingReview();

        HistoricalEventResponse after = HistoricalEventResponse.from(repository.save(event));
        auditor.updated(AUDIT_TYPE, id, before, after);
        return after;
    }

    @Transactional
    public void delete(Long villageId, Long id) {
        HistoricalEvent event = findEvent(villageId, id);
        HistoricalEventResponse before = HistoricalEventResponse.from(event);
        repository.delete(event);
        auditor.deleted(AUDIT_TYPE, id, before);
    }

    private void apply(HistoricalEvent event, HistoricalEventRequest request, Source source) {
        event.setTitle(request.title().trim());
        event.setDescription(request.description().trim());
        event.setEventYear(request.eventYear());
        event.setSource(source);
    }

    /** The year is optional, but a documented historical event cannot be in the future. */
    private void validateYear(Integer year) {
        if (year != null && year > Year.now().getValue()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "eventYear cannot be in the future");
        }
    }

    private HistoricalEvent findEvent(Long villageId, Long id) {
        return repository.findByIdAndVillageId(id, villageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Historical event " + id + " not found for village " + villageId));
    }

    private Source findSource(Long sourceId) {
        return sourceRepository.findById(sourceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Source not found with id: " + sourceId));
    }
}