
package com.qaryati.village;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import org.mockito.ArgumentCaptor;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Join;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
class VillageServiceTest {

    @Test
    void shouldRejectNegativePageNumber() {
        VillageService service = new VillageService(null, null, null);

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
        VillageService service = new VillageService(null, null, null);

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
        VillageService service = new VillageService(null, null, null);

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
        VillageService service = new VillageService(null, null, null);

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
        VillageService service = new VillageService(null, null, null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.searchVillages(
                        null, null, null,
                        0, 10, "nameAr", "random"
                )
        );

        assertEquals(400, exception.getStatusCode().value());
    }

    @Test
    void shouldSearchVillagesByName() {
        VillageRepository repository = mock(VillageRepository.class);

        when(repository.findAll(
                org.mockito.ArgumentMatchers.<Specification<Village>>any(),
                any(Pageable.class)
        )).thenReturn(new PageImpl<>(List.of()));

        VillageService service = new VillageService(repository, null, null);

        Page<VillageResponse> result = service.searchVillages(
                "عصيرة", null, null,
                0, 10, "nameAr", "asc"
        );

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldApplySearchAndPagination() {
        VillageRepository repository = mock(VillageRepository.class);

        when(repository.findAll(
                org.mockito.ArgumentMatchers.<Specification<Village>>any(),
                any(Pageable.class)
        )).thenReturn(new PageImpl<>(List.of()));

        VillageService service = new VillageService(repository, null, null);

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
                pageable.getSort().getOrderFor("nameAr").getDirection()
        );
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldSearchVillageByArabicName() {
        Root<Village> root = mock(Root.class);
        CriteriaQuery<?> query = mock(CriteriaQuery.class);
        CriteriaBuilder cb = mock(CriteriaBuilder.class);

        Path<String> nameAr = mock(Path.class);
        Path<String> nameEn = mock(Path.class);

        when(root.<String>get("nameAr")).thenReturn(nameAr);
        when(root.<String>get("nameEn")).thenReturn(nameEn);

        when(cb.lower(nameAr)).thenReturn(nameAr);
        when(cb.lower(nameEn)).thenReturn(nameEn);

        Predicate predicate = mock(Predicate.class);
        when(cb.like(any(), any(String.class))).thenReturn(predicate);
        when(cb.or(any(Predicate.class), any(Predicate.class)))
                .thenReturn(predicate);

        VillageSpecification.hasName("عصيرة")
                .toPredicate(root, query, cb);

        verify(cb).like(nameAr, "%عصيرة%");
        verify(cb).like(nameEn, "%عصيرة%");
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
        when(governorate.<Long>get("id")).thenReturn(governorateId);
        when(cb.equal(governorateId, 1L)).thenReturn(predicate);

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
        VillageRepository repository = mock(VillageRepository.class);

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
                new VillageService(repository, null, null);

        Page<VillageResponse> result = service.searchVillages(
                null, null, null,
                0, 2, "id", "asc"
        );

        assertEquals(3, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
        assertEquals(0, result.getNumber());
        assertEquals(2, result.getSize());
    }

}
