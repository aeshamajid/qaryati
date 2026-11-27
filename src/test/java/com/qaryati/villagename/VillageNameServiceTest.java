
package com.qaryati.villagename;

import com.qaryati.source.SourceRepository;
import com.qaryati.village.Village;
import com.qaryati.village.VillageRepository;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class VillageNameServiceTest {

    private final VillageNameRepository nameRepository =
            mock(VillageNameRepository.class);

    private final VillageRepository villageRepository =
            mock(VillageRepository.class);

    private final SourceRepository sourceRepository =
            mock(SourceRepository.class);

    private final VillageNameService service =
            new VillageNameService(
                    nameRepository,
                    villageRepository,
                    sourceRepository
            );

    private VillageNameRequest validRequest() {
        return new VillageNameRequest(
                1L,
                "اسم بديل",
                "ALTERNATIVE",
                null
        );
    }

    @Test
    void shouldReturnNamesForExistingVillage() {
        when(villageRepository.existsById(1L)).thenReturn(true);

        Village village = mock(Village.class);
        when(village.getId()).thenReturn(1L);

        VillageName name = new VillageName();
        name.setVillage(village);
        name.setName("اسم بديل");
        name.setNameType("ALTERNATIVE");
        name.setVerificationStatus("PENDING");

        when(nameRepository.findByVillageId(1L))
                .thenReturn(List.of(name));

        List<VillageNameResponse> result =
                service.getNamesByVillageId(1L);

        assertEquals(1, result.size());
        assertEquals("اسم بديل", result.get(0).name());
        assertEquals(1L, result.get(0).villageId());
        assertEquals("PENDING", result.get(0).verificationStatus());
    }

    @Test
    void shouldReturnEmptyListWhenVillageHasNoNames() {
        when(villageRepository.existsById(1L)).thenReturn(true);

        when(nameRepository.findByVillageId(1L))
                .thenReturn(List.of());

        List<VillageNameResponse> result =
                service.getNamesByVillageId(1L);

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldReturn404WhenVillageDoesNotExistForGet() {
        when(villageRepository.existsById(999L)).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.getNamesByVillageId(999L)
        );

        assertEquals(404, exception.getStatusCode().value());

        verify(nameRepository, never()).findByVillageId(any());
    }

    @Test
    void shouldRejectCreatingNameForNonExistingVillage() {
        when(villageRepository.findById(1L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createVillageName(validRequest())
        );

        assertEquals(404, exception.getStatusCode().value());

        verify(nameRepository, never()).saveAndFlush(any());
    }

    @Test
    void shouldRejectInvalidSource() {
        Village village = mock(Village.class);

        when(villageRepository.findById(1L))
                .thenReturn(Optional.of(village));

        when(sourceRepository.existsById(999L))
                .thenReturn(false);

        VillageNameRequest request = new VillageNameRequest(
                1L,
                "اسم بديل",
                "ALTERNATIVE",
                999L
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createVillageName(request)
        );

        assertEquals(400, exception.getStatusCode().value());

        verify(nameRepository, never()).saveAndFlush(any());
    }

    @Test
    void shouldCreateVillageNameWithPendingStatus() {
        Village village = mock(Village.class);
        when(village.getId()).thenReturn(1L);

        when(villageRepository.findById(1L))
                .thenReturn(Optional.of(village));

        when(nameRepository.saveAndFlush(any(VillageName.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        VillageNameResponse response =
                service.createVillageName(validRequest());

        assertEquals(1L, response.villageId());
        assertEquals("اسم بديل", response.name());
        assertEquals("ALTERNATIVE", response.nameType());
        assertEquals("PENDING", response.verificationStatus());

        ArgumentCaptor<VillageName> captor =
                ArgumentCaptor.forClass(VillageName.class);

        verify(nameRepository).saveAndFlush(captor.capture());

        assertEquals("PENDING",
                captor.getValue().getVerificationStatus());
    }
}
