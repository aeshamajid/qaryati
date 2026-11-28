
package com.qaryati.conflict;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/data-conflicts")
public class DataConflictController {

    private final DataConflictService conflictService;

    public DataConflictController(DataConflictService conflictService) {
        this.conflictService = conflictService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public ResponseEntity<DataConflictResponse> createConflict(
            @Valid @RequestBody CreateDataConflictRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(conflictService.createConflict(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'REVIEWER')")
    public ResponseEntity<List<DataConflictResponse>> getAllConflicts() {
        return ResponseEntity.ok(conflictService.getAllConflicts());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'REVIEWER')")
    public ResponseEntity<DataConflictResponse> getConflictById(
            @PathVariable Long id) {

        return ResponseEntity.ok(conflictService.getConflictById(id));
    }

    @GetMapping("/village/{villageId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'REVIEWER')")
    public ResponseEntity<List<DataConflictResponse>> getConflictsByVillage(
            @PathVariable Long villageId) {

        return ResponseEntity.ok(
                conflictService.getConflictsByVillage(villageId));
    }

    @GetMapping("/status/{status}")
    @PreAuthorize("hasAnyRole('ADMIN', 'REVIEWER')")
    public ResponseEntity<List<DataConflictResponse>> getConflictsByStatus(
            @PathVariable String status) {

        return ResponseEntity.ok(
                conflictService.getConflictsByStatus(status));
    }

    @PatchMapping("/{id}/resolve")
    @PreAuthorize("hasAnyRole('ADMIN', 'REVIEWER')")
    public ResponseEntity<DataConflictResponse> resolveConflict(
            @PathVariable Long id,
            @Valid @RequestBody ResolveDataConflictRequest request) {

        return ResponseEntity.ok(
                conflictService.resolveConflict(id, request));
    }
}
