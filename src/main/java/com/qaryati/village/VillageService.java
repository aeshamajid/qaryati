
package com.qaryati.village;

import com.qaryati.content.ContentAuditor;
import com.qaryati.governorate.Governorate;
import com.qaryati.governorate.GovernorateRepository;
import com.qaryati.source.SourceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.jpa.domain.Specification;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import java.util.Set;
import com.qaryati.content.VerificationStatus;
import java.util.Locale;

@Service
public class VillageService {

    static final String AUDIT_TYPE = "VILLAGE";

    private final VillageRepository villageRepository;
    private final GovernorateRepository governorateRepository;
    private final SourceRepository sourceRepository;
    private final ContentAuditor auditor;

    public VillageService(
            VillageRepository villageRepository,
            GovernorateRepository governorateRepository,
            SourceRepository sourceRepository,
            ContentAuditor auditor) {

        this.villageRepository = villageRepository;
        this.governorateRepository = governorateRepository;
        this.sourceRepository = sourceRepository;
        this.auditor = auditor;
    }

    // GET all villages
    @Transactional(readOnly = true)
    public List<VillageResponse> getAllVillages() {
        return villageRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // Search, filter, sort and paginate villages
    @Transactional(readOnly = true)
    public Page<VillageResponse> searchVillages(
            String search,
            Long governorateId,
            String status,
            int page,
            int size,
            String sortBy,
            String direction) {

        // Validate pagination values
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page must be >= 0 and size must be between 1 and 100"
            );
        }

        // Validate and normalize verification status
        if (status != null && !status.isBlank()) {
            try {
                status = VerificationStatus.valueOf(
                        status.trim().toUpperCase(Locale.ROOT)
                ).name();
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Status must be PENDING, VERIFIED or REJECTED"
                );
            }
        } else {
            status = null;
        }

        // Only allow sorting by supported fields
        Set<String> allowedSortFields = Set.of(
                "id",
                "nameAr",
                "nameEn",
                "createdAt",
                "updatedAt"
        );

        if (!allowedSortFields.contains(sortBy)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid sortBy field"
            );
        }

        // Validate sorting direction
        if (!direction.equalsIgnoreCase("asc")
                && !direction.equalsIgnoreCase("desc")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Direction must be asc or desc"
            );
        }

        Sort.Direction sortDirection =
                Sort.Direction.fromString(direction);

        Sort sort = Sort.by(sortDirection, sortBy)
                .and(Sort.by(Sort.Direction.ASC, "id"));

        Pageable pageable = PageRequest.of(page, size, sort);

        // Combine search and filtering conditions
        Specification<Village> specification =
                Specification.allOf(
                        VillageSpecification.hasName(search),
                        VillageSpecification.hasGovernorate(governorateId),
                        VillageSpecification.hasVerificationStatus(status)
                );

        return villageRepository.findAll(specification, pageable)
                .map(this::toResponse);
    }

    // GET village by ID
    @Transactional(readOnly = true)
    public VillageResponse getVillageById(Long id) {
        Village village = villageRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Village not found"
                ));

        return toResponse(village);
    }

    // POST - Create a new village
    @Transactional
    public VillageResponse createVillage(VillageRequest request) {

        Governorate governorate = governorateRepository
                .findById(request.governorateId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Governorate not found"
                ));

        validateSource(request.identitySourceId());
        validateSource(request.nameOriginSourceId());
        validateSource(request.administrativeSourceId());
        validateSource(request.locationSourceId());

        validateCoordinates(request);

        Village village = new Village();
        applyRequest(village, request, governorate);
        village.setVerificationStatus("PENDING");

        Village savedVillage = villageRepository.saveAndFlush(village);

        VillageResponse created = toResponse(savedVillage);

        auditor.created(AUDIT_TYPE, created.id(), created);

        return created;
    }

    // PUT - Update an existing village
    @Transactional
    public VillageResponse updateVillage(Long id, VillageRequest request) {

        Village village = villageRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Village not found"
                ));

        Governorate governorate = governorateRepository
                .findById(request.governorateId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Governorate not found"
                ));

        validateSource(request.identitySourceId());
        validateSource(request.nameOriginSourceId());
        validateSource(request.administrativeSourceId());
        validateSource(request.locationSourceId());

        validateCoordinates(request);

        // Capture the previous state before modifying the entity
        VillageResponse before = toResponse(village);

        applyRequest(village, request, governorate);

        // Modified information must be reviewed again
        village.setVerificationStatus("PENDING");
        village.setUpdatedAt(LocalDateTime.now());

        Village savedVillage = villageRepository.saveAndFlush(village);

        VillageResponse after = toResponse(savedVillage);

        auditor.updated(AUDIT_TYPE, id, before, after);

        return after;
    }

    // DELETE - Delete an existing village
    @Transactional
    public void deleteVillage(Long id) {

        Village village = villageRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Village not found"
                ));

        // Capture the state before deleting the entity
        VillageResponse before = toResponse(village);

        villageRepository.delete(village);
        villageRepository.flush();

        auditor.deleted(AUDIT_TYPE, id, before);
    }

    // Check if a source exists
    private void validateSource(Long sourceId) {
        if (sourceId != null && !sourceRepository.existsById(sourceId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Source not found: " + sourceId
            );
        }
    }

    // Latitude and longitude must be provided together
    private void validateCoordinates(VillageRequest request) {
        if ((request.latitude() == null) != (request.longitude() == null)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Latitude and longitude must be provided together"
            );
        }
    }

    // Copy request data to the village entity
    private void applyRequest(
            Village village,
            VillageRequest request,
            Governorate governorate) {

        village.setGovernorate(governorate);
        village.setNameAr(request.nameAr());
        village.setNameEn(request.nameEn());
        village.setNameOrigin(request.nameOrigin());
        village.setIdentitySourceId(request.identitySourceId());
        village.setNameOriginSourceId(request.nameOriginSourceId());
        village.setLocalAuthority(request.localAuthority());
        village.setAdministrativeSourceId(request.administrativeSourceId());
        village.setLatitude(request.latitude());
        village.setLongitude(request.longitude());
        village.setLocationDescription(request.locationDescription());
        village.setLocationSourceId(request.locationSourceId());
    }

    // Convert Village entity to response DTO
    private VillageResponse toResponse(Village village) {
        return new VillageResponse(
                village.getId(),
                village.getGovernorate().getId(),
                village.getNameAr(),
                village.getNameEn(),
                village.getNameOrigin(),
                village.getIdentitySourceId(),
                village.getNameOriginSourceId(),
                village.getLocalAuthority(),
                village.getAdministrativeSourceId(),
                village.getLatitude(),
                village.getLongitude(),
                village.getLocationDescription(),
                village.getLocationSourceId(),
                village.getVerificationStatus(),
                village.getCreatedAt(),
                village.getUpdatedAt()
        );
    }
}
