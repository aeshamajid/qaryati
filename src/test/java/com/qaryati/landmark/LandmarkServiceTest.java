package com.qaryati.landmark;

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

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for landmark rules: type filtering, paired coordinates,
 * optional description, and re-review after edits.
 */
@ExtendWith(MockitoExtension.class)
class LandmarkServiceTest {

    private static final Long VILLAGE_ID = 1L;
    private static final Long SOURCE_ID = 5L;
    private static final Long LANDMARK_ID = 30L;
    private static final BigDecimal LAT = new BigDecimal("32.221100");
    private static final BigDecimal LNG = new BigDecimal("35.254400");

    @Mock
    private LandmarkRepository repository;

    @Mock
    private SourceRepository sourceRepository;

    @Mock
    private VillageGuard villageGuard;

    @Mock
    private ContentAuditor auditor;

    @InjectMocks
    private LandmarkService service;

    private Source source;

    @BeforeEach
    void setUp() {
        source = new Source();
        source.setTitle("Ministry of Tourism Survey");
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
    void list_withoutType_returnsAllLandmarks() {
        when(repository.findByVillageIdOrderByNameAsc(VILLAGE_ID))
                .thenReturn(List.of(landmark("Ein Al-Balad", LandmarkType.SPRING),
                        landmark("Old Mosque", LandmarkType.RELIGIOUS_SITE)));

        List<LandmarkResponse> result = service.list(VILLAGE_ID, null);

        assertThat(result).hasSize(2);
        verify(repository, never()).findByVillageIdAndLandmarkTypeOrderByNameAsc(any(), any());
    }

    @Test
    void list_withType_returnsOnlyThatType() {
        when(repository.findByVillageIdAndLandmarkTypeOrderByNameAsc(VILLAGE_ID, LandmarkType.SPRING))
                .thenReturn(List.of(landmark("Ein Al-Balad", LandmarkType.SPRING)));

        List<LandmarkResponse> result = service.list(VILLAGE_ID, LandmarkType.SPRING);

        assertThat(result)
                .extracting(LandmarkResponse::landmarkType)
                .containsExactly(LandmarkType.SPRING);
        verify(repository, never()).findByVillageIdOrderByNameAsc(any());
    }

    // ---------- create ----------

    @Test
    void create_withCoordinates_savesTrimmedLandmarkAsPending() {
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.save(any(Landmark.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LandmarkResponse response = service.create(VILLAGE_ID, new LandmarkRequest(
                "  Ein Al-Balad  ", LandmarkType.SPRING, "  Main village spring.  ", LAT, LNG, SOURCE_ID));

        assertThat(response.name()).isEqualTo("Ein Al-Balad");
        assertThat(response.description()).isEqualTo("Main village spring.");
        assertThat(response.latitude()).isEqualByComparingTo(LAT);
        assertThat(response.longitude()).isEqualByComparingTo(LNG);
        assertThat(response.verificationStatus()).isEqualTo(VerificationStatus.PENDING);
    }

    @Test
    void create_withoutCoordinatesAndBlankDescription_storesNulls() {
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.save(any(Landmark.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LandmarkResponse response = service.create(VILLAGE_ID, new LandmarkRequest(
                "Old Mosque", LandmarkType.RELIGIOUS_SITE, "   ", null, null, SOURCE_ID));

        assertThat(response.description()).isNull();
        assertThat(response.latitude()).isNull();
        assertThat(response.longitude()).isNull();
    }

    @Test
    void create_withOnlyLatitude_returns400AndDoesNotSave() {
        LandmarkRequest request = new LandmarkRequest(
                "Ein Al-Balad", LandmarkType.SPRING, null, LAT, null, SOURCE_ID);

        assertStatus(() -> service.create(VILLAGE_ID, request), HttpStatus.BAD_REQUEST);
        verify(repository, never()).save(any());
    }

    @Test
    void create_withOnlyLongitude_returns400AndDoesNotSave() {
        LandmarkRequest request = new LandmarkRequest(
                "Ein Al-Balad", LandmarkType.SPRING, null, null, LNG, SOURCE_ID);

        assertStatus(() -> service.create(VILLAGE_ID, request), HttpStatus.BAD_REQUEST);
        verify(repository, never()).save(any());
    }

    @Test
    void create_withUnknownSource_returns400AndDoesNotSave() {
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.empty());

        assertStatus(() -> service.create(VILLAGE_ID, validRequest()), HttpStatus.BAD_REQUEST);
        verify(repository, never()).save(any());
    }

    // ---------- update ----------

    @Test
    void update_resetsVerifiedLandmarkToPending() {
        Landmark existing = landmark("Old name", LandmarkType.OTHER);
        ReflectionTestUtils.setField(existing, "verificationStatus", VerificationStatus.VERIFIED);

        when(repository.findByIdAndVillageId(LANDMARK_ID, VILLAGE_ID)).thenReturn(Optional.of(existing));
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.save(existing)).thenReturn(existing);

        LandmarkResponse response = service.update(VILLAGE_ID, LANDMARK_ID, validRequest());

        assertThat(response.name()).isEqualTo("Ein Al-Balad");
        assertThat(response.landmarkType()).isEqualTo(LandmarkType.SPRING);
        assertThat(response.verificationStatus()).isEqualTo(VerificationStatus.PENDING);
    }

    @Test
    void update_whenLandmarkDoesNotExist_returns404() {
        when(repository.findByIdAndVillageId(LANDMARK_ID, VILLAGE_ID)).thenReturn(Optional.empty());

        assertStatus(() -> service.update(VILLAGE_ID, LANDMARK_ID, validRequest()), HttpStatus.NOT_FOUND);
    }

    // ---------- delete ----------

    @Test
    void delete_whenLandmarkExists_deletesIt() {
        Landmark existing = landmark("Ein Al-Balad", LandmarkType.SPRING);
        when(repository.findByIdAndVillageId(LANDMARK_ID, VILLAGE_ID)).thenReturn(Optional.of(existing));

        service.delete(VILLAGE_ID, LANDMARK_ID);

        verify(repository).delete(existing);
    }

    @Test
    void delete_whenLandmarkDoesNotExist_returns404AndDeletesNothing() {
        when(repository.findByIdAndVillageId(LANDMARK_ID, VILLAGE_ID)).thenReturn(Optional.empty());

        assertStatus(() -> service.delete(VILLAGE_ID, LANDMARK_ID), HttpStatus.NOT_FOUND);
        verify(repository, never()).delete(any());
    }

    // ---------- helpers ----------

    private LandmarkRequest validRequest() {
        return new LandmarkRequest("Ein Al-Balad", LandmarkType.SPRING, "Main village spring.", LAT, LNG, SOURCE_ID);
    }

    private Landmark landmark(String name, LandmarkType type) {
        Landmark landmark = new Landmark();
        landmark.setVillageId(VILLAGE_ID);
        landmark.setName(name);
        landmark.setLandmarkType(type);
        landmark.setSource(source);
        return landmark;
    }

    private void assertStatus(ThrowingCallable call, HttpStatus expected) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode()).isEqualTo(expected));
    }
}