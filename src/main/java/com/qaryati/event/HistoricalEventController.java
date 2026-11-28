package com.qaryati.event;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Reading is public. Creating and updating require ADMIN or EDITOR; deleting requires ADMIN.
 */
@RestController
@RequestMapping("/api/v1/villages/{villageId}/historical-events")
public class HistoricalEventController {

    private final HistoricalEventService service;

    public HistoricalEventController(HistoricalEventService service) {
        this.service = service;
    }

    /** Village timeline: oldest events first, undated events last. */
    @GetMapping
    public List<HistoricalEventResponse> getTimeline(@PathVariable Long villageId) {
        return service.getTimeline(villageId);
    }

    @GetMapping("/{id}")
    public HistoricalEventResponse getById(@PathVariable Long villageId, @PathVariable Long id) {
        return service.getById(villageId, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public HistoricalEventResponse create(@PathVariable Long villageId,
                                          @Valid @RequestBody HistoricalEventRequest request) {
        return service.create(villageId, request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public HistoricalEventResponse update(@PathVariable Long villageId,
                                          @PathVariable Long id,
                                          @Valid @RequestBody HistoricalEventRequest request) {
        return service.update(villageId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long villageId, @PathVariable Long id) {
        service.delete(villageId, id);
    }
}