
package com.qaryati.nearbyplace;

import com.qaryati.content.ContentAuditor;
import com.qaryati.village.Village;
import com.qaryati.village.VillageRepository;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class NearbyPlaceServiceTest {

    private final NearbyPlaceRepository nearbyRepository =
            mock(NearbyPlaceRepository.class);

    private final VillageRepository villageRepository =
            mock(VillageRepository.class);

    private final JdbcTemplate jdbcTemplate =
            mock(JdbcTemplate.class);

    private final ContentAuditor auditor =
            mock(ContentAuditor.class);

    private final NearbyPlaceService service =
            new NearbyPlaceService(
                    nearbyRepository,
                    villageRepository,
                    jdbcTemplate,
                    auditor
            );

    private Village village(Long id) {
        Village result = mock(Village.class);
        when(result.getId()).thenReturn(id);
        return result;
    }

    private NearbyPlaceRequest request(
            Long villageId,
            Long nearbyVillageId,
            BigDecimal distance,
            Long sourceId
    ) {
        return new NearbyPlaceRequest(
                villageId,
                nearbyVillageId,
                "Test Nearby Place",
                "OTHER",
                "NORTH",
                distance,
                sourceId
        );
    }

    private void validSource(Long sourceId) {
        when(jdbcTemplate.queryForObject(
                anyString(),
                eq(Integer.class),
                eq(sourceId)
        )).thenReturn(1);
    }

    @Test
    void shouldReturnNearbyPlacesForExistingVillage() {
        when(villageRepository.existsById(1L))
                .thenReturn(true);

        Village existingVillage = village(1L);

        NearbyPlace place = new NearbyPlace();
        place.setVillage(existingVillage);
        place.setPlaceName("Nearby Place");
        place.setPlaceType("OTHER");
        place.setSourceId(1L);
        place.setVerificationStatus("PENDING");

        when(nearbyRepository.findByVillageId(1L))
                .thenReturn(List.of(place));

        List<NearbyPlaceResponse> result =
                service.getNearbyPlacesByVillageId(1L);

        assertEquals(1, result.size());
        assertEquals("Nearby Place", result.get(0).placeName());
        assertEquals(1L, result.get(0).villageId());

        verifyNoInteractions(auditor);
    }

    @Test
    void shouldReturnEmptyListWhenNoNearbyPlacesExist() {
        when(villageRepository.existsById(1L))
                .thenReturn(true);

        when(nearbyRepository.findByVillageId(1L))
                .thenReturn(List.of());

        List<NearbyPlaceResponse> result =
                service.getNearbyPlacesByVillageId(1L);

        assertTrue(result.isEmpty());

        verifyNoInteractions(auditor);
    }

    @Test
    void shouldReturn404ForMissingVillageOnGet() {
        when(villageRepository.existsById(999L))
                .thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getNearbyPlacesByVillageId(999L)
        );

        assertEquals(404, exception.getStatusCode().value());

        verify(nearbyRepository, never())
                .findByVillageId(any());

        verifyNoInteractions(auditor);
    }

    @Test
    void shouldRejectCreateForMissingVillage() {
        when(villageRepository.findById(1L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createNearbyPlace(
                        request(
                                1L,
                                null,
                                new BigDecimal("2.50"),
                                1L
                        )
                )
        );

        assertEquals(404, exception.getStatusCode().value());

        verify(nearbyRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(auditor);
    }

    @Test
    void shouldRejectVillageNearbyItself() {
        Village existingVillage = village(1L);

        when(villageRepository.findById(1L))
                .thenReturn(Optional.of(existingVillage));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createNearbyPlace(
                        request(
                                1L,
                                1L,
                                new BigDecimal("2.50"),
                                1L
                        )
                )
        );

        assertEquals(400, exception.getStatusCode().value());

        verify(nearbyRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(auditor);
    }

    @Test
    void shouldRejectMissingNearbyVillage() {
        Village existingVillage = village(1L);

        when(villageRepository.findById(1L))
                .thenReturn(Optional.of(existingVillage));

        when(villageRepository.findById(2L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createNearbyPlace(
                        request(
                                1L,
                                2L,
                                new BigDecimal("2.50"),
                                1L
                        )
                )
        );

        assertEquals(404, exception.getStatusCode().value());

        verify(nearbyRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(auditor);
    }

    @Test
    void shouldRejectInvalidSource() {
        Village existingVillage = village(1L);

        when(villageRepository.findById(1L))
                .thenReturn(Optional.of(existingVillage));

        when(jdbcTemplate.queryForObject(
                anyString(),
                eq(Integer.class),
                eq(999L)
        )).thenReturn(0);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createNearbyPlace(
                        request(
                                1L,
                                null,
                                new BigDecimal("2.50"),
                                999L
                        )
                )
        );

        assertEquals(400, exception.getStatusCode().value());

        verify(nearbyRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(auditor);
    }

    @Test
    void shouldRejectNegativeDistance() {
        Village existingVillage = village(1L);

        when(villageRepository.findById(1L))
                .thenReturn(Optional.of(existingVillage));

        validSource(1L);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createNearbyPlace(
                        request(
                                1L,
                                null,
                                new BigDecimal("-2.50"),
                                1L
                        )
                )
        );

        assertEquals(400, exception.getStatusCode().value());

        verify(nearbyRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(auditor);
    }

    @Test
    void shouldCreateNearbyPlaceWithPendingStatus() {
        Village existingVillage = village(1L);

        when(villageRepository.findById(1L))
                .thenReturn(Optional.of(existingVillage));

        validSource(1L);

        when(nearbyRepository.saveAndFlush(any(NearbyPlace.class)))
                .thenAnswer(invocation -> {
                    NearbyPlace place = invocation.getArgument(0);

                    ReflectionTestUtils.setField(
                            place, "id", 10L
                    );

                    return place;
                });

        NearbyPlaceResponse response =
                service.createNearbyPlace(
                        request(
                                1L,
                                null,
                                new BigDecimal("2.50"),
                                1L
                        )
                );

        assertEquals(10L, response.id());
        assertEquals(1L, response.villageId());
        assertNull(response.nearbyVillageId());
        assertEquals("Test Nearby Place", response.placeName());
        assertEquals("PENDING", response.verificationStatus());

        assertEquals(
                new BigDecimal("2.50"),
                response.distanceKm()
        );

        ArgumentCaptor<NearbyPlace> captor =
                ArgumentCaptor.forClass(NearbyPlace.class);

        verify(nearbyRepository)
                .saveAndFlush(captor.capture());

        assertEquals(
                "PENDING",
                captor.getValue().getVerificationStatus()
        );

        verify(auditor).created(
                "NEARBY_PLACE",
                10L,
                response
        );
    }

    @Test
    void shouldCreatePlaceLinkedToAnotherVillage() {
        Village existingVillage = village(1L);
        Village secondVillage = village(2L);

        when(villageRepository.findById(1L))
                .thenReturn(Optional.of(existingVillage));

        when(villageRepository.findById(2L))
                .thenReturn(Optional.of(secondVillage));

        validSource(1L);

        when(nearbyRepository.saveAndFlush(any(NearbyPlace.class)))
                .thenAnswer(invocation -> {
                    NearbyPlace place = invocation.getArgument(0);

                    ReflectionTestUtils.setField(
                            place, "id", 11L
                    );

                    return place;
                });

        NearbyPlaceResponse response =
                service.createNearbyPlace(
                        request(
                                1L,
                                2L,
                                new BigDecimal("3.00"),
                                1L
                        )
                );

        assertEquals(11L, response.id());
        assertEquals(1L, response.villageId());
        assertEquals(2L, response.nearbyVillageId());
        assertEquals(1L, response.sourceId());
        assertEquals("PENDING", response.verificationStatus());

        verify(auditor).created(
                "NEARBY_PLACE",
                11L,
                response
        );
    }

    @Test
    void shouldNotRecordAuditWhenSavingFails() {
        Village existingVillage = village(1L);

        when(villageRepository.findById(1L))
                .thenReturn(Optional.of(existingVillage));

        validSource(1L);

        when(nearbyRepository.saveAndFlush(any(NearbyPlace.class)))
                .thenThrow(new IllegalStateException("Save failed"));

        assertThrows(
                IllegalStateException.class,
                () -> service.createNearbyPlace(
                        request(
                                1L,
                                null,
                                new BigDecimal("2.50"),
                                1L
                        )
                )
        );

        verifyNoInteractions(auditor);
    }
}
