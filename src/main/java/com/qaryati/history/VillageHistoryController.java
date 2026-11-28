package com.qaryati.history;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Reading is public. Creating or replacing the overview requires ADMIN or EDITOR; deleting requires ADMIN.
 */
@RestController
@RequestMapping("/api/v1/villages/{villageId}/history")
public class VillageHistoryController {

    private final VillageHistoryService service;

    public VillageHistoryController(VillageHistoryService service) {
        this.service = service;
    }

    @GetMapping
    public VillageHistoryResponse get(@PathVariable Long villageId) {
        return service.get(villageId);
    }

    /** Returns 201 when the overview is created, 200 when an existing one is replaced. */
    @PutMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public ResponseEntity<VillageHistoryResponse> upsert(@PathVariable Long villageId,
                                                         @Valid @RequestBody VillageHistoryRequest request) {
        VillageHistoryService.UpsertResult result = service.upsert(villageId, request);
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.history());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long villageId) {
        service.delete(villageId);
    }
}