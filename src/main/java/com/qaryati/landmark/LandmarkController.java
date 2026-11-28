package com.qaryati.landmark;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Reading is public. Creating and updating require ADMIN or EDITOR; deleting requires ADMIN.
 */
@RestController
@RequestMapping("/api/v1/villages/{villageId}/landmarks")
public class LandmarkController {

    private final LandmarkService service;

    public LandmarkController(LandmarkService service) {
        this.service = service;
    }

    /** Example: GET /api/v1/villages/1/landmarks?type=SPRING */
    @GetMapping
    public List<LandmarkResponse> list(@PathVariable Long villageId,
                                       @RequestParam(required = false) LandmarkType type) {
        return service.list(villageId, type);
    }

    @GetMapping("/{id}")
    public LandmarkResponse getById(@PathVariable Long villageId, @PathVariable Long id) {
        return service.getById(villageId, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public LandmarkResponse create(@PathVariable Long villageId,
                                   @Valid @RequestBody LandmarkRequest request) {
        return service.create(villageId, request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public LandmarkResponse update(@PathVariable Long villageId,
                                   @PathVariable Long id,
                                   @Valid @RequestBody LandmarkRequest request) {
        return service.update(villageId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long villageId, @PathVariable Long id) {
        service.delete(villageId, id);
    }
}