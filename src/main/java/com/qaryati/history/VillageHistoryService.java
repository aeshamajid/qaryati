package com.qaryati.history;

import com.qaryati.content.ContentAuditor;
import com.qaryati.content.VillageGuard;
import com.qaryati.source.Source;
import com.qaryati.source.SourceRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@Service
public class VillageHistoryService {

    static final String AUDIT_TYPE = "VILLAGE_HISTORY";

    private final VillageHistoryRepository repository;
    private final SourceRepository sourceRepository;
    private final VillageGuard villageGuard;
    private final ContentAuditor auditor;

    public VillageHistoryService(VillageHistoryRepository repository,
                                 SourceRepository sourceRepository,
                                 VillageGuard villageGuard,
                                 ContentAuditor auditor) {
        this.repository = repository;
        this.sourceRepository = sourceRepository;
        this.villageGuard = villageGuard;
        this.auditor = auditor;
    }

    /** Result of a PUT: the saved overview and whether it was newly created. */
    public record UpsertResult(VillageHistoryResponse history, boolean created) {
    }

    @Transactional(readOnly = true)
    public VillageHistoryResponse get(Long villageId) {
        villageGuard.requireExists(villageId);
        return VillageHistoryResponse.from(findHistory(villageId));
    }

    /**
     * Creates the village overview if it does not exist, otherwise replaces it.
     * Any change sends the overview back to PENDING so it is reviewed again.
     */
    @Transactional
    public UpsertResult upsert(Long villageId, VillageHistoryRequest request) {
        villageGuard.requireExists(villageId);
        Source source = findSource(request.sourceId());

        Optional<VillageHistory> existing = repository.findByVillageId(villageId);
        VillageHistoryResponse before = existing.map(VillageHistoryResponse::from).orElse(null);

        VillageHistory history = existing.orElseGet(() -> {
            VillageHistory created = new VillageHistory();
            created.setVillageId(villageId);
            return created;
        });

        history.setOverview(request.overview().trim());
        history.setSource(source);
        history.markPendingReview();

        VillageHistory saved = saveOrConflict(history);
        VillageHistoryResponse after = VillageHistoryResponse.from(saved);

        if (before == null) {
            auditor.created(AUDIT_TYPE, saved.getId(), after);
        } else {
            auditor.updated(AUDIT_TYPE, saved.getId(), before, after);
        }
        return new UpsertResult(after, existing.isEmpty());
    }

    @Transactional
    public void delete(Long villageId) {
        villageGuard.requireExists(villageId);
        VillageHistory history = findHistory(villageId);
        VillageHistoryResponse before = VillageHistoryResponse.from(history);
        repository.delete(history);
        auditor.deleted(AUDIT_TYPE, history.getId(), before);
    }

    /**
     * Two concurrent PUTs for a village without an overview could both try to insert.
     * The UNIQUE constraint on village_id rejects the second one, reported as 409.
     */
    private VillageHistory saveOrConflict(VillageHistory history) {
        try {
            return repository.saveAndFlush(history);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The village overview was modified concurrently, please retry");
        }
    }

    private VillageHistory findHistory(Long villageId) {
        return repository.findByVillageId(villageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No historical overview found for village " + villageId));
    }

    private Source findSource(Long sourceId) {
        return sourceRepository.findById(sourceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Source not found with id: " + sourceId));
    }
}