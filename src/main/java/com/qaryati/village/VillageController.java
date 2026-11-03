
package com.qaryati.village;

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
}
