package com.qaryati.event;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
    public HistoricalEventResponse create(@PathVariable Long villageId,
                                          @Valid @RequestBody HistoricalEventRequest request) {
        return service.create(villageId, request);
    }

    @PutMapping("/{id}")
    public HistoricalEventResponse update(@PathVariable Long villageId,
                                          @PathVariable Long id,
                                          @Valid @RequestBody HistoricalEventRequest request) {
        return service.update(villageId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long villageId, @PathVariable Long id) {
        service.delete(villageId, id);
    }
}