
package com.qaryati.villagename;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/village-names")
public class VillageNameController {

    private final VillageNameService villageNameService;

    public VillageNameController(VillageNameService villageNameService) {
        this.villageNameService = villageNameService;
    }

    // GET names belonging to a specific village
    @GetMapping("/village/{villageId}")
    public List<VillageNameResponse> getNamesByVillageId(
            @PathVariable Long villageId) {

        return villageNameService.getNamesByVillageId(villageId);
    }

    // POST a new village name
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VillageNameResponse createVillageName(
            @Valid @RequestBody VillageNameRequest request) {

        return villageNameService.createVillageName(request);
    }
}
