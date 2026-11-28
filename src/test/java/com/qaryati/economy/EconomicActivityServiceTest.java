package com.qaryati.economy;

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

/** Unit tests for economic activity rules: type filtering, optional description, re-review after edits. */
@ExtendWith(MockitoExtension.class)
class EconomicActivityServiceTest {

    private static final Long VILLAGE_ID = 1L;
    private static final Long SOURCE_ID = 5L;
    private static final Long ACTIVITY_ID = 50L;

    @Mock
    private EconomicActivityRepository repository;

    @Mock
    private SourceRepository sourceRepository;

    @Mock
    private VillageGuard villageGuard;

    @Mock
    private ContentAuditor auditor;

    @InjectMocks
    private EconomicActivityService service;

    private Source source;

    @BeforeEach
    void setUp() {
        source = new Source();
        source.setTitle("Ministry of Agriculture Report");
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
    void list_withoutType_returnsAllActivities() {
        when(repository.findByVillageIdOrderByNameAsc(VILLAGE_ID))
                .thenReturn(List.of(activity("Olives", ActivityType.CROP),
                        activity("Pottery", ActivityType.CRAFT)));

        assertThat(service.list(VILLAGE_ID, null)).hasSize(2);
        verify(repository, never()).findByVillageIdAndActivityTypeOrderByNameAsc(any(), any());
    }

    @Test
    void list_withType_returnsOnlyThatType() {
        when(repository.findByVillageIdAndActivityTypeOrderByNameAsc(VILLAGE_ID, ActivityType.CROP))
                .thenReturn(List.of(activity("Olives", ActivityType.CROP)));

        List<EconomicActivityResponse> result = service.list(VILLAGE_ID, ActivityType.CROP);

        assertThat(result)
                .extracting(EconomicActivityResponse::activityType)
                .containsExactly(ActivityType.CROP);
        verify(repository, never()).findByVillageIdOrderByNameAsc(any());
    }

    // ---------- create ----------

    @Test
    void create_withValidRequest_savesTrimmedActivityAsPending() {
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.save(any(EconomicActivity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        EconomicActivityResponse response = service.create(VILLAGE_ID, new EconomicActivityRequest(
                "  Olives  ", ActivityType.CROP, "  Main crop of the village.  ", SOURCE_ID));

        assertThat(response.name()).isEqualTo("Olives");
        assertThat(response.description()).isEqualTo("Main crop of the village.");
        assertThat(response.verificationStatus()).isEqualTo(VerificationStatus.PENDING);
    }

    @Test
    void create_withBlankDescription_storesNull() {
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.save(any(EconomicActivity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        EconomicActivityResponse response = service.create(VILLAGE_ID, new EconomicActivityRequest(
                "Sheep farming", ActivityType.LIVESTOCK, "   ", SOURCE_ID));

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
    void update_resetsVerifiedActivityToPending() {
        EconomicActivity existing = activity("Old name", ActivityType.OTHER);
        ReflectionTestUtils.setField(existing, "verificationStatus", VerificationStatus.VERIFIED);

        when(repository.findByIdAndVillageId(ACTIVITY_ID, VILLAGE_ID)).thenReturn(Optional.of(existing));
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.save(existing)).thenReturn(existing);

        EconomicActivityResponse response = service.update(VILLAGE_ID, ACTIVITY_ID, validRequest());

        assertThat(response.name()).isEqualTo("Olives");
        assertThat(response.activityType()).isEqualTo(ActivityType.CROP);
        assertThat(response.verificationStatus()).isEqualTo(VerificationStatus.PENDING);
    }

    @Test
    void update_whenActivityDoesNotExist_returns404() {
        when(repository.findByIdAndVillageId(ACTIVITY_ID, VILLAGE_ID)).thenReturn(Optional.empty());

        assertStatus(() -> service.update(VILLAGE_ID, ACTIVITY_ID, validRequest()), HttpStatus.NOT_FOUND);
    }

    // ---------- delete ----------

    @Test
    void delete_whenActivityExists_deletesIt() {
        EconomicActivity existing = activity("Olives", ActivityType.CROP);
        when(repository.findByIdAndVillageId(ACTIVITY_ID, VILLAGE_ID)).thenReturn(Optional.of(existing));

        service.delete(VILLAGE_ID, ACTIVITY_ID);

        verify(repository).delete(existing);
    }

    @Test
    void delete_whenActivityDoesNotExist_returns404AndDeletesNothing() {
        when(repository.findByIdAndVillageId(ACTIVITY_ID, VILLAGE_ID)).thenReturn(Optional.empty());

        assertStatus(() -> service.delete(VILLAGE_ID, ACTIVITY_ID), HttpStatus.NOT_FOUND);
        verify(repository, never()).delete(any());
    }

    // ---------- helpers ----------

    private EconomicActivityRequest validRequest() {
        return new EconomicActivityRequest("Olives", ActivityType.CROP, "Main crop of the village.", SOURCE_ID);
    }

    private EconomicActivity activity(String name, ActivityType type) {
        EconomicActivity activity = new EconomicActivity();
        activity.setVillageId(VILLAGE_ID);
        activity.setName(name);
        activity.setActivityType(type);
        activity.setSource(source);
        return activity;
    }

    private void assertStatus(ThrowingCallable call, HttpStatus expected) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode()).isEqualTo(expected));
    }
}