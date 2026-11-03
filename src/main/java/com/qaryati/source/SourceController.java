
package com.qaryati.source;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/sources")
public class SourceController {

    private final SourceService sourceService;

    public SourceController(SourceService sourceService) {
        this.sourceService = sourceService;
    }

    @GetMapping
    public List<SourceResponse> getAllSources() {
        return sourceService.getAllSources();
    }

    @GetMapping("/{id}")
    public SourceResponse getSourceById(@PathVariable Long id) {
        return sourceService.getSourceById(id);
    }
}
