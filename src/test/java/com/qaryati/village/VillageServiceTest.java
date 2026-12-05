package com.qaryati.village;

import com.qaryati.content.ContentAuditor;
import com.qaryati.governorate.Governorate;
import com.qaryati.governorate.GovernorateRepository;
import com.qaryati.source.SourceRepository;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import com.qaryati.villagename.VillageName;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class VillageServiceTest {

    private final ContentAuditor auditor = mock(ContentAuditor.class);

    // ==========================================
    // PART 1: Pagination and Sorting Tests
    // ==========================================

    @Test
    void shouldRejectNegativePageNumber() {
        VillageService service =
                new VillageService(null, null, null, auditor);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.searchVillages(
                        null, null, null,
                        -1, 10, "id", "asc"
                )
        );

        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void shouldRejectZeroPageSize() {
        VillageService service =
                new VillageService(null, null, null, auditor);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.searchVillages(
                        null, null, null,
                        0, 0, "id", "asc"
                )
        );

        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void shouldRejectPageSizeAbove100() {
        VillageService service =
                new VillageService(null, null, null, auditor);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.searchVillages(
                        null, null, null,
                        0, 101, "id", "asc"
                )
        );

        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void shouldRejectInvalidSortField() {
        VillageService service =
                new VillageService(null, null, null, auditor);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.searchVillages(
                        null, null, null,
                        0, 10, "invalidField", "asc"
                )
        );

        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void shouldRejectInvalidSortDirection() {
        VillageService service =
                new VillageService(null, null, null, auditor);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.searchVillages(
                        null, null, null,
                        0, 10, "nameAr", "random"
                )
        );

        assertEquals(400, exception.getStatusCode().value());
    }

    // ==========================================
    // PART 2: Search and Filtering Tests
    // ==========================================

    @Test
    void shouldSearchVillagesByName() {
        VillageRepository repository =
                mock(VillageRepository.class);

        when(repository.findAll(
                org.mockito.ArgumentMatchers.<Specification<Village>>any(),
                any(Pageable.class)
        )).thenReturn(new PageImpl<>(List.of()));

        VillageService service =
                new VillageService(repository, null, null, auditor);

        Page<VillageResponse> result = service.searchVillages(
                "عصيرة", null, null,
                0, 10, "nameAr", "asc"
        );

        assertTrue(result.isEmpty());
        verifyNoInteractions(auditor);
    }

    @Test
    void shouldApplySearchAndPagination() {
        VillageRepository repository =
                mock(VillageRepository.class);

        when(repository.findAll(
                org.mockito.ArgumentMatchers.<Specification<Village>>any(),
                any(Pageable.class)
        )).thenReturn(new PageImpl<>(List.of()));

        VillageService service =
                new VillageService(repository, null, null, auditor);

        service.searchVillages(
                "عصيرة", 1L, "PENDING",
                0, 5, "nameAr", "desc"
        );

        ArgumentCaptor<Pageable> captor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(repository).findAll(
                org.mockito.ArgumentMatchers.<Specification<Village>>any(),
                captor.capture()
        );

        Pageable pageable = captor.getValue();

        assertEquals(0, pageable.getPageNumber());
        assertEquals(5, pageable.getPageSize());

        assertEquals(
                Sort.Direction.DESC,
                pageable.getSort()
                        .getOrderFor("nameAr")
                        .getDirection()
        );
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldSearchVillageByArabicName() {
        Root<Village> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);
        Subquery<Long> subquery = mock(Subquery.class);
        Root<VillageName> nameRoot = mock(Root.class);

        Path<String> nameAr = mock(Path.class);
        Path<String> nameEn = mock(Path.class);
        Path<String> alternativeName = mock(Path.class);
        Path<Long> nameId = mock(Path.class);
        Path<Object> outerId = mock(Path.class);
        Path<Object> innerId = mock(Path.class);
        Path<Object> villagePath = mock(Path.class);

        Predicate arabicMatch = mock(Predicate.class);
        Predicate englishMatch = mock(Predicate.class);
        Predicate aliasMatch = mock(Predicate.class);
        Predicate sameVillage = mock(Predicate.class);
        Predicate exists = mock(Predicate.class);
        Predicate combined = mock(Predicate.class);

        when(root.<String>get("nameAr")).thenReturn(nameAr);
        when(root.<String>get("nameEn")).thenReturn(nameEn);
        when(root.<Object>get("id")).thenReturn(outerId);
        when(query.subquery(Long.class)).thenReturn(subquery);
        when(subquery.from(VillageName.class)).thenReturn(nameRoot);
        when(nameRoot.<Long>get("id")).thenReturn(nameId);
        when(nameRoot.<String>get("name")).thenReturn(alternativeName);
        when(nameRoot.<Object>get("village")).thenReturn(villagePath);
        when(villagePath.<Object>get("id")).thenReturn(innerId);
        when(subquery.select(nameId)).thenReturn(subquery);

        when(cb.lower(nameAr)).thenReturn(nameAr);
        when(cb.lower(nameEn)).thenReturn(nameEn);
        when(cb.lower(alternativeName)).thenReturn(alternativeName);

        String pattern = "%عصيرة%";
        when(cb.equal(innerId, outerId)).thenReturn(sameVillage);
        when(cb.like(nameAr, pattern)).thenReturn(arabicMatch);
        when(cb.like(nameEn, pattern)).thenReturn(englishMatch);
        when(cb.like(alternativeName, pattern)).thenReturn(aliasMatch);
        when(cb.exists(subquery)).thenReturn(exists);
        when(cb.or(arabicMatch, englishMatch, exists)).thenReturn(combined);

        Predicate result = VillageSpecification.hasName("عصيرة")
                .toPredicate(root, query, cb);

        verify(cb).like(nameAr, pattern);
        verify(cb).like(nameEn, pattern);
        verify(cb).like(alternativeName, pattern);
        verify(subquery).where(sameVillage, aliasMatch);
        verify(cb).exists(subquery);
        assertSame(combined, result);
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldFilterVillagesByGovernorate() {
        Root<Village> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);

        Path<Object> governorate = mock(Path.class);
        Path<Long> governorateId = mock(Path.class);
        Predicate predicate = mock(Predicate.class);

        when(root.get("governorate")).thenReturn(governorate);

        when(governorate.<Long>get("id"))
                .thenReturn(governorateId);

        when(cb.equal(governorateId, 1L))
                .thenReturn(predicate);

        Predicate result = VillageSpecification
                .hasGovernorate(1L)
                .toPredicate(root, query, cb);

        verify(cb).equal(governorateId, 1L);
        assertEquals(predicate, result);
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldFilterVillagesByStatus() {
        Root<Village> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);

        Path<String> statusPath = mock(Path.class);
        Predicate predicate = mock(Predicate.class);

        when(root.<String>get("verificationStatus"))
                .thenReturn(statusPath);

        when(cb.upper(statusPath)).thenReturn(statusPath);

        when(cb.equal(statusPath, "PENDING"))
                .thenReturn(predicate);

        Predicate result = VillageSpecification
                .hasVerificationStatus("pending")
                .toPredicate(root, query, cb);

        verify(cb).equal(statusPath, "PENDING");
        assertEquals(predicate, result);
    }

    @Test
    void shouldReturnCorrectPaginationMetadata() {
        VillageRepository repository =
                mock(VillageRepository.class);

        Pageable pageable = PageRequest.of(
                0, 2, Sort.by("id").ascending()
        );

        Page<Village> mockPage = new PageImpl<>(
                List.of(),
                pageable,
                3
        );

        when(repository.findAll(
                org.mockito.ArgumentMatchers.<Specification<Village>>any(),
                any(Pageable.class)
        )).thenReturn(mockPage);

        VillageService service =
                new VillageService(repository, null, null, auditor);

        Page<VillageResponse> result = service.searchVillages(
                null, null, null,
                0, 2, "id", "asc"
        );

        assertEquals(3, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
        assertEquals(0, result.getNumber());
        assertEquals(2, result.getSize());
    }

    // ==========================================
    // PART 3: Village CRUD and Validation Tests
    // ==========================================

    private VillageRequest validRequest() {
        return new VillageRequest(
                1L,
                "عصيرة الشمالية",
                "Asira ash-Shamaliya",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }

    private VillageService createService(
            VillageRepository villageRepository,
            GovernorateRepository governorateRepository,
            SourceRepository sourceRepository
    ) {
        return new VillageService(
                villageRepository,
                governorateRepository,
                sourceRepository,
                auditor
        );
    }

    @Test
    void shouldRejectCreatingVillageWithInvalidGovernorate() {
        VillageRepository villageRepository =
                mock(VillageRepository.class);

        GovernorateRepository governorateRepository =
                mock(GovernorateRepository.class);

        SourceRepository sourceRepository =
                mock(SourceRepository.class);

        when(governorateRepository.findById(1L))
                .thenReturn(Optional.empty());

        VillageService service = createService(
                villageRepository,
                governorateRepository,
                sourceRepository
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createVillage(validRequest())
        );

        assertEquals(400, exception.getStatusCode().value());

        verify(villageRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(auditor);
    }

    @Test
    void shouldRejectCreatingVillageWithInvalidSource() {
        VillageRepository villageRepository =
                mock(VillageRepository.class);

        GovernorateRepository governorateRepository =
                mock(GovernorateRepository.class);

        SourceRepository sourceRepository =
                mock(SourceRepository.class);

        Governorate governorate = mock(Governorate.class);

        when(governorateRepository.findById(1L))
                .thenReturn(Optional.of(governorate));

        when(sourceRepository.existsById(999L))
                .thenReturn(false);

        VillageRequest request = new VillageRequest(
                1L,
                "عصيرة الشمالية",
                "Asira ash-Shamaliya",
                null,
                999L,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );

        VillageService service = createService(
                villageRepository,
                governorateRepository,
                sourceRepository
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createVillage(request)
        );

        assertEquals(400, exception.getStatusCode().value());

        verify(villageRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(auditor);
    }

    @Test
    void shouldRejectLatitudeWithoutLongitude() {
        VillageRepository villageRepository =
                mock(VillageRepository.class);

        GovernorateRepository governorateRepository =
                mock(GovernorateRepository.class);

        SourceRepository sourceRepository =
                mock(SourceRepository.class);

        Governorate governorate = mock(Governorate.class);

        when(governorateRepository.findById(1L))
                .thenReturn(Optional.of(governorate));

        VillageRequest request = new VillageRequest(
                1L,
                "عصيرة الشمالية",
                "Asira ash-Shamaliya",
                null,
                null,
                null,
                null,
                null,
                new BigDecimal("32.2500"),
                null,
                null,
                null
        );

        VillageService service = createService(
                villageRepository,
                governorateRepository,
                sourceRepository
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createVillage(request)
        );

        assertEquals(400, exception.getStatusCode().value());

        verify(villageRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(auditor);
    }

    @Test
    void shouldReturn404WhenVillageDoesNotExist() {
        VillageRepository villageRepository =
                mock(VillageRepository.class);

        when(villageRepository.findById(999L))
                .thenReturn(Optional.empty());

        VillageService service =
                createService(villageRepository, null, null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getVillageById(999L)
        );

        assertEquals(404, exception.getStatusCode().value());

        verifyNoInteractions(auditor);
    }

    @Test
    void shouldRejectUpdatingNonExistingVillage() {
        VillageRepository villageRepository =
                mock(VillageRepository.class);

        when(villageRepository.findById(999L))
                .thenReturn(Optional.empty());

        VillageService service =
                createService(villageRepository, null, null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateVillage(999L, validRequest())
        );

        assertEquals(404, exception.getStatusCode().value());

        verify(villageRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(auditor);
    }

    @Test
    void shouldCreateVillageWithPendingStatus() {
        VillageRepository villageRepository =
                mock(VillageRepository.class);

        GovernorateRepository governorateRepository =
                mock(GovernorateRepository.class);

        SourceRepository sourceRepository =
                mock(SourceRepository.class);

        Governorate governorate = mock(Governorate.class);

        when(governorate.getId()).thenReturn(1L);

        when(governorateRepository.findById(1L))
                .thenReturn(Optional.of(governorate));

        when(villageRepository.saveAndFlush(any(Village.class)))
                .thenAnswer(invocation -> {
                    Village village = invocation.getArgument(0);

                    ReflectionTestUtils.setField(
                            village, "id", 10L
                    );

                    return village;
                });

        VillageService service = createService(
                villageRepository,
                governorateRepository,
                sourceRepository
        );

        VillageResponse response =
                service.createVillage(validRequest());

        assertEquals(10L, response.id());
        assertEquals("PENDING", response.verificationStatus());
        assertEquals("عصيرة الشمالية", response.nameAr());
        assertEquals(1L, response.governorateId());

        verify(villageRepository, times(1))
                .saveAndFlush(any(Village.class));

        // Verify that village creation is audited
        verify(auditor).created(
                "VILLAGE",
                10L,
                response
        );
    }

    @Test
    void shouldUpdateVillageWithoutChangingCreatedAt() {
        VillageRepository villageRepository =
                mock(VillageRepository.class);

        GovernorateRepository governorateRepository =
                mock(GovernorateRepository.class);

        SourceRepository sourceRepository =
                mock(SourceRepository.class);

        Governorate governorate = mock(Governorate.class);

        when(governorate.getId()).thenReturn(1L);

        LocalDateTime originalCreatedAt =
                LocalDateTime.of(2026, 1, 1, 10, 0);

        Village village = new Village();

        ReflectionTestUtils.setField(village, "id", 10L);

        village.setGovernorate(governorate);
        village.setNameAr("الاسم القديم");
        village.setNameEn("Old Name");
        village.setVerificationStatus("VERIFIED");

        ReflectionTestUtils.setField(
                village,
                "createdAt",
                originalCreatedAt
        );

        when(villageRepository.findById(10L))
                .thenReturn(Optional.of(village));

        when(governorateRepository.findById(1L))
                .thenReturn(Optional.of(governorate));

        when(villageRepository.saveAndFlush(any(Village.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        VillageService service = createService(
                villageRepository,
                governorateRepository,
                sourceRepository
        );

        VillageResponse response =
                service.updateVillage(10L, validRequest());

        assertEquals("عصيرة الشمالية", response.nameAr());
        assertEquals("Asira ash-Shamaliya", response.nameEn());
        assertEquals(originalCreatedAt, response.createdAt());
        assertNotNull(response.updatedAt());

        // Updated information must be reviewed again
        assertEquals("PENDING", response.verificationStatus());

        verify(villageRepository, times(1))
                .saveAndFlush(any(Village.class));

        // Verify old and new values in the audit operation
        ArgumentCaptor<VillageResponse> beforeCaptor =
                ArgumentCaptor.forClass(VillageResponse.class);

        verify(auditor).updated(
                eq("VILLAGE"),
                eq(10L),
                beforeCaptor.capture(),
                eq(response)
        );

        VillageResponse before = beforeCaptor.getValue();

        assertEquals("VERIFIED", before.verificationStatus());
        assertEquals("Old Name", before.nameEn());
        assertEquals("الاسم القديم", before.nameAr());
        assertEquals(originalCreatedAt, before.createdAt());
    }

    // ==========================================
    // PART 4: Delete and Audit Tests
    // ==========================================

    @Test
    void shouldDeleteVillageAndRecordAudit() {
        VillageRepository villageRepository =
                mock(VillageRepository.class);

        Governorate governorate = mock(Governorate.class);

        when(governorate.getId()).thenReturn(1L);

        Village village = new Village();

        ReflectionTestUtils.setField(village, "id", 10L);

        village.setGovernorate(governorate);
        village.setNameAr("عصيرة الشمالية");
        village.setNameEn("Asira ash-Shamaliya");
        village.setVerificationStatus("VERIFIED");

        when(villageRepository.findById(10L))
                .thenReturn(Optional.of(village));

        VillageService service =
                createService(villageRepository, null, null);

        service.deleteVillage(10L);

        verify(villageRepository).delete(village);
        verify(villageRepository).flush();

        ArgumentCaptor<VillageResponse> captor =
                ArgumentCaptor.forClass(VillageResponse.class);

        verify(auditor).deleted(
                eq("VILLAGE"),
                eq(10L),
                captor.capture()
        );

        VillageResponse before = captor.getValue();

        assertEquals(10L, before.id());
        assertEquals("عصيرة الشمالية", before.nameAr());
        assertEquals("Asira ash-Shamaliya", before.nameEn());
        assertEquals("VERIFIED", before.verificationStatus());
    }

    @Test
    void shouldRejectDeletingNonExistingVillageWithoutAudit() {
        VillageRepository villageRepository =
                mock(VillageRepository.class);

        when(villageRepository.findById(999L))
                .thenReturn(Optional.empty());

        VillageService service =
                createService(villageRepository, null, null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.deleteVillage(999L)
        );

        assertEquals(404, exception.getStatusCode().value());

        verify(villageRepository, never())
                .delete(any(Village.class));

        verifyNoInteractions(auditor);
    }
}
