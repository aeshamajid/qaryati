
package com.qaryati.village;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
@RestController
@RequestMapping("/api/v1/villages")
public class VillageController {

    private final VillageService villageService;

    public VillageController(VillageService villageService) {
        this.villageService = villageService;
    }

    // GET villages with search, filtering, sorting and pagination
    @GetMapping
    public Page<VillageResponse> getAllVillages(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long governorateId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {

        return villageService.searchVillages(
                search,
                governorateId,
                status,
                page,
                size,
                sortBy,
                direction
        );
    }

    // GET village by ID
    @GetMapping("/{id}")
    public VillageResponse getVillageById(@PathVariable Long id) {
        return villageService.getVillageById(id);
    }
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    // POST - Create a new village
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VillageResponse createVillage(
            @Valid @RequestBody VillageRequest request) {

        return villageService.createVillage(request);
    }
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    // PUT - Update an existing village
    @PutMapping("/{id}")
    public VillageResponse updateVillage(
            @PathVariable Long id,
            @Valid @RequestBody VillageRequest request) {

        return villageService.updateVillage(id, request);
    }

    @PreAuthorize("hasRole('ADMIN')")
    // DELETE - Delete a village by ID
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteVillage(@PathVariable Long id) {
        villageService.deleteVillage(id);
    }

}
