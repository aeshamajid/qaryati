package com.qaryati.economy;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Reading is public. Creating and updating require ADMIN or EDITOR; deleting requires ADMIN.
 */
@RestController
@RequestMapping("/api/v1/villages/{villageId}/economic-activities")
public class EconomicActivityController {

    private final EconomicActivityService service;

    public EconomicActivityController(EconomicActivityService service) {
        this.service = service;
    }

    /** Example: GET /api/v1/villages/1/economic-activities?type=CROP */
    @GetMapping
    public List<EconomicActivityResponse> list(@PathVariable Long villageId,
                                               @RequestParam(required = false) ActivityType type) {
        return service.list(villageId, type);
    }

    @GetMapping("/{id}")
    public EconomicActivityResponse getById(@PathVariable Long villageId, @PathVariable Long id) {
        return service.getById(villageId, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public EconomicActivityResponse create(@PathVariable Long villageId,
                                           @Valid @RequestBody EconomicActivityRequest request) {
        return service.create(villageId, request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public EconomicActivityResponse update(@PathVariable Long villageId,
                                           @PathVariable Long id,
                                           @Valid @RequestBody EconomicActivityRequest request) {
        return service.update(villageId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long villageId, @PathVariable Long id) {
        service.delete(villageId, id);
    }
}