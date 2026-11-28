package com.qaryati.heritage;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Reading is public. Creating and updating require ADMIN or EDITOR; deleting requires ADMIN.
 */
@RestController
@RequestMapping("/api/v1/villages/{villageId}/cultural-heritage")
public class CulturalHeritageController {

    private final CulturalHeritageService service;

    public CulturalHeritageController(CulturalHeritageService service) {
        this.service = service;
    }

    /** Example: GET /api/v1/villages/1/cultural-heritage?type=TRADITIONAL_FOOD */
    @GetMapping
    public List<CulturalHeritageResponse> list(@PathVariable Long villageId,
                                               @RequestParam(required = false) HeritageType type) {
        return service.list(villageId, type);
    }

    @GetMapping("/{id}")
    public CulturalHeritageResponse getById(@PathVariable Long villageId, @PathVariable Long id) {
        return service.getById(villageId, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public CulturalHeritageResponse create(@PathVariable Long villageId,
                                           @Valid @RequestBody CulturalHeritageRequest request) {
        return service.create(villageId, request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public CulturalHeritageResponse update(@PathVariable Long villageId,
                                           @PathVariable Long id,
                                           @Valid @RequestBody CulturalHeritageRequest request) {
        return service.update(villageId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long villageId, @PathVariable Long id) {
        service.delete(villageId, id);
    }
}