package com.qaryati.heritage;

import com.qaryati.content.ContentAuditor;
import com.qaryati.content.VerificationStatus;
import com.qaryati.content.VillageGuard;
import com.qaryati.source.Source;
import com.qaryati.source.SourceRepository;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Unit tests for cultural heritage rules: type filtering, optional description, re-review after edits. */
@ExtendWith(MockitoExtension.class)
class CulturalHeritageServiceTest {

    private static final Long VILLAGE_ID = 1L;
    private static final Long SOURCE_ID = 5L;
    private static final Long HERITAGE_ID = 40L;

    @Mock
    private CulturalHeritageRepository repository;

    @Mock
    private SourceRepository sourceRepository;

    @Mock
    private VillageGuard villageGuard;

    @Mock
    private ContentAuditor auditor;

    @InjectMocks
    private CulturalHeritageService service;

    private Source source;

    @BeforeEach
    void setUp() {
        source = new Source();
        source.setTitle("Palestinian Heritage Center");
    }

    // ---------- list ----------

    @Test
    void list_whenVillageDoesNotExist_returns404() {
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
                .when(villageGuard).requireExists(VILLAGE_ID);

        assertStatus(() -> service.list(VILLAGE_ID, null), HttpStatus.NOT_FOUND);
        verifyNoInteractions(repository);
    }

    @Test
    void list_withoutType_returnsAllItems() {
        when(repository.findByVillageIdOrderByNameAsc(VILLAGE_ID))
                .thenReturn(List.of(heritage("Embroidery", HeritageType.TRADITIONAL_CRAFT),
                        heritage("Musakhan", HeritageType.TRADITIONAL_FOOD)));

        assertThat(service.list(VILLAGE_ID, null)).hasSize(2);
        verify(repository, never()).findByVillageIdAndHeritageTypeOrderByNameAsc(any(), any());
    }

    @Test
    void list_withType_returnsOnlyThatType() {
        when(repository.findByVillageIdAndHeritageTypeOrderByNameAsc(VILLAGE_ID, HeritageType.TRADITIONAL_FOOD))
                .thenReturn(List.of(heritage("Musakhan", HeritageType.TRADITIONAL_FOOD)));

        List<CulturalHeritageResponse> result = service.list(VILLAGE_ID, HeritageType.TRADITIONAL_FOOD);

        assertThat(result)
                .extracting(CulturalHeritageResponse::heritageType)
                .containsExactly(HeritageType.TRADITIONAL_FOOD);
        verify(repository, never()).findByVillageIdOrderByNameAsc(any());
    }

    // ---------- create ----------

    @Test
    void create_withValidRequest_savesTrimmedItemAsPending() {
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.save(any(CulturalHeritage.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CulturalHeritageResponse response = service.create(VILLAGE_ID, new CulturalHeritageRequest(
                "  Embroidery  ", HeritageType.TRADITIONAL_CRAFT, "  Cross-stitch patterns.  ", SOURCE_ID));

        assertThat(response.name()).isEqualTo("Embroidery");
        assertThat(response.description()).isEqualTo("Cross-stitch patterns.");
        assertThat(response.verificationStatus()).isEqualTo(VerificationStatus.PENDING);
    }

    @Test
    void create_withBlankDescription_storesNull() {
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.save(any(CulturalHeritage.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CulturalHeritageResponse response = service.create(VILLAGE_ID, new CulturalHeritageRequest(
                "Dabke", HeritageType.FOLK_ART, "   ", SOURCE_ID));

        assertThat(response.description()).isNull();
    }

    @Test
    void create_withUnknownSource_returns400AndDoesNotSave() {
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.empty());

        assertStatus(() -> service.create(VILLAGE_ID, validRequest()), HttpStatus.BAD_REQUEST);
        verify(repository, never()).save(any());
    }

    // ---------- update ----------

    @Test
    void update_resetsVerifiedItemToPending() {
        CulturalHeritage existing = heritage("Old name", HeritageType.OTHER);
        ReflectionTestUtils.setField(existing, "verificationStatus", VerificationStatus.VERIFIED);

        when(repository.findByIdAndVillageId(HERITAGE_ID, VILLAGE_ID)).thenReturn(Optional.of(existing));
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.save(existing)).thenReturn(existing);

        CulturalHeritageResponse response = service.update(VILLAGE_ID, HERITAGE_ID, validRequest());

        assertThat(response.name()).isEqualTo("Embroidery");
        assertThat(response.heritageType()).isEqualTo(HeritageType.TRADITIONAL_CRAFT);
        assertThat(response.verificationStatus()).isEqualTo(VerificationStatus.PENDING);
    }

    @Test
    void update_whenItemDoesNotExist_returns404() {
        when(repository.findByIdAndVillageId(HERITAGE_ID, VILLAGE_ID)).thenReturn(Optional.empty());

        assertStatus(() -> service.update(VILLAGE_ID, HERITAGE_ID, validRequest()), HttpStatus.NOT_FOUND);
    }

    // ---------- delete ----------

    @Test
    void delete_whenItemExists_deletesIt() {
        CulturalHeritage existing = heritage("Embroidery", HeritageType.TRADITIONAL_CRAFT);
        when(repository.findByIdAndVillageId(HERITAGE_ID, VILLAGE_ID)).thenReturn(Optional.of(existing));

        service.delete(VILLAGE_ID, HERITAGE_ID);

        verify(repository).delete(existing);
    }

    @Test
    void delete_whenItemDoesNotExist_returns404AndDeletesNothing() {
        when(repository.findByIdAndVillageId(HERITAGE_ID, VILLAGE_ID)).thenReturn(Optional.empty());

        assertStatus(() -> service.delete(VILLAGE_ID, HERITAGE_ID), HttpStatus.NOT_FOUND);
        verify(repository, never()).delete(any());
    }

    // ---------- helpers ----------

    private CulturalHeritageRequest validRequest() {
        return new CulturalHeritageRequest("Embroidery", HeritageType.TRADITIONAL_CRAFT,
                "Cross-stitch patterns.", SOURCE_ID);
    }

    private CulturalHeritage heritage(String name, HeritageType type) {
        CulturalHeritage heritage = new CulturalHeritage();
        heritage.setVillageId(VILLAGE_ID);
        heritage.setName(name);
        heritage.setHeritageType(type);
        heritage.setSource(source);
        return heritage;
    }

    private void assertStatus(ThrowingCallable call, HttpStatus expected) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode()).isEqualTo(expected));
    }
}