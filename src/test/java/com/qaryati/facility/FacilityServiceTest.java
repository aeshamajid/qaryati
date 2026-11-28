package com.qaryati.facility;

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

/** Unit tests for facility rules: type filtering, optional description, re-review after edits. */
@ExtendWith(MockitoExtension.class)
class FacilityServiceTest {

    private static final Long VILLAGE_ID = 1L;
    private static final Long SOURCE_ID = 5L;
    private static final Long FACILITY_ID = 60L;

    @Mock
    private FacilityRepository repository;

    @Mock
    private SourceRepository sourceRepository;

    @Mock
    private VillageGuard villageGuard;

    @Mock
    private ContentAuditor auditor;

    @InjectMocks
    private FacilityService service;

    private Source source;

    @BeforeEach
    void setUp() {
        source = new Source();
        source.setTitle("Village Council Records");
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
    void list_withoutType_returnsAllFacilities() {
        when(repository.findByVillageIdOrderByNameAsc(VILLAGE_ID))
                .thenReturn(List.of(facility("Boys School", FacilityType.SCHOOL),
                        facility("Health Clinic", FacilityType.CLINIC)));

        assertThat(service.list(VILLAGE_ID, null)).hasSize(2);
        verify(repository, never()).findByVillageIdAndFacilityTypeOrderByNameAsc(any(), any());
    }

    @Test
    void list_withType_returnsOnlyThatType() {
        when(repository.findByVillageIdAndFacilityTypeOrderByNameAsc(VILLAGE_ID, FacilityType.SCHOOL))
                .thenReturn(List.of(facility("Boys School", FacilityType.SCHOOL)));

        List<FacilityResponse> result = service.list(VILLAGE_ID, FacilityType.SCHOOL);

        assertThat(result)
                .extracting(FacilityResponse::facilityType)
                .containsExactly(FacilityType.SCHOOL);
        verify(repository, never()).findByVillageIdOrderByNameAsc(any());
    }

    // ---------- create ----------

    @Test
    void create_withValidRequest_savesTrimmedFacilityAsPending() {
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.save(any(Facility.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FacilityResponse response = service.create(VILLAGE_ID, new FacilityRequest(
                "  Boys School  ", FacilityType.SCHOOL, "  Secondary school.  ", SOURCE_ID));

        assertThat(response.name()).isEqualTo("Boys School");
        assertThat(response.description()).isEqualTo("Secondary school.");
        assertThat(response.verificationStatus()).isEqualTo(VerificationStatus.PENDING);
    }

    @Test
    void create_withBlankDescription_storesNull() {
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.save(any(Facility.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FacilityResponse response = service.create(VILLAGE_ID, new FacilityRequest(
                "Public Library", FacilityType.LIBRARY, "   ", SOURCE_ID));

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
    void update_resetsVerifiedFacilityToPending() {
        Facility existing = facility("Old name", FacilityType.OTHER);
        ReflectionTestUtils.setField(existing, "verificationStatus", VerificationStatus.VERIFIED);

        when(repository.findByIdAndVillageId(FACILITY_ID, VILLAGE_ID)).thenReturn(Optional.of(existing));
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.save(existing)).thenReturn(existing);

        FacilityResponse response = service.update(VILLAGE_ID, FACILITY_ID, validRequest());

        assertThat(response.name()).isEqualTo("Boys School");
        assertThat(response.facilityType()).isEqualTo(FacilityType.SCHOOL);
        assertThat(response.verificationStatus()).isEqualTo(VerificationStatus.PENDING);
    }

    @Test
    void update_whenFacilityDoesNotExist_returns404() {
        when(repository.findByIdAndVillageId(FACILITY_ID, VILLAGE_ID)).thenReturn(Optional.empty());

        assertStatus(() -> service.update(VILLAGE_ID, FACILITY_ID, validRequest()), HttpStatus.NOT_FOUND);
    }

    // ---------- delete ----------

    @Test
    void delete_whenFacilityExists_deletesIt() {
        Facility existing = facility("Boys School", FacilityType.SCHOOL);
        when(repository.findByIdAndVillageId(FACILITY_ID, VILLAGE_ID)).thenReturn(Optional.of(existing));

        service.delete(VILLAGE_ID, FACILITY_ID);

        verify(repository).delete(existing);
    }

    @Test
    void delete_whenFacilityDoesNotExist_returns404AndDeletesNothing() {
        when(repository.findByIdAndVillageId(FACILITY_ID, VILLAGE_ID)).thenReturn(Optional.empty());

        assertStatus(() -> service.delete(VILLAGE_ID, FACILITY_ID), HttpStatus.NOT_FOUND);
        verify(repository, never()).delete(any());
    }

    // ---------- helpers ----------

    private FacilityRequest validRequest() {
        return new FacilityRequest("Boys School", FacilityType.SCHOOL, "Secondary school.", SOURCE_ID);
    }

    private Facility facility(String name, FacilityType type) {
        Facility facility = new Facility();
        facility.setVillageId(VILLAGE_ID);
        facility.setName(name);
        facility.setFacilityType(type);
        facility.setSource(source);
        return facility;
    }

    private void assertStatus(ThrowingCallable call, HttpStatus expected) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode()).isEqualTo(expected));
    }
}