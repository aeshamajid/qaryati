
package com.qaryati.village;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/villages")
public class VillageController {

    private final VillageService villageService;

    public VillageController(VillageService villageService) {
        this.villageService = villageService;
    }

    @GetMapping
    public List<VillageResponse> getAllVillages() {
        return villageService.getAllVillages();
    }

    @GetMapping("/{id}")
    public VillageResponse getVillageById(@PathVariable Long id) {
        return villageService.getVillageById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VillageResponse createVillage(
            @Valid @RequestBody VillageRequest request) {
        return villageService.createVillage(request);
    }

    @PutMapping("/{id}")
    public VillageResponse updateVillage(
            @PathVariable Long id,
            @Valid @RequestBody VillageRequest request) {
        return villageService.updateVillage(id, request);
    }
}
