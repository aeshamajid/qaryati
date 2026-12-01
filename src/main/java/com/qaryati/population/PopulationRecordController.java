package com.qaryati.population;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Reading is public. Creating and updating require ADMIN or EDITOR; deleting requires ADMIN.
 */
@RestController
@RequestMapping("/api/v1/villages/{villageId}/population-records")
public class PopulationRecordController {

    private final PopulationRecordService service;

    public PopulationRecordController(PopulationRecordService service) {
        this.service = service;
    }

    @GetMapping
    public List<PopulationRecordResponse> getHistory(@PathVariable Long villageId) {
        return service.getHistory(villageId);
    }

    @GetMapping("/{id}")
    public PopulationRecordResponse getById(@PathVariable Long villageId, @PathVariable Long id) {
        return service.getById(villageId, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public PopulationRecordResponse create(@PathVariable Long villageId,
                                           @Valid @RequestBody PopulationRecordRequest request) {
        return service.create(villageId, request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public PopulationRecordResponse update(@PathVariable Long villageId,
                                           @PathVariable Long id,
                                           @Valid @RequestBody PopulationRecordRequest request) {
        return service.update(villageId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long villageId, @PathVariable Long id) {
        service.delete(villageId, id);
    }
}