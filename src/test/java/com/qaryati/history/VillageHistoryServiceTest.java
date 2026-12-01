package com.qaryati.history;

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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import com.qaryati.content.ContentAuditor;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for the village historical overview rules:
 * one overview per village, upsert semantics, and re-review after edits.
 */
@ExtendWith(MockitoExtension.class)
class VillageHistoryServiceTest {

    private static final Long VILLAGE_ID = 1L;
    private static final Long SOURCE_ID = 5L;

    @Mock
    private VillageHistoryRepository repository;

    @Mock
    private SourceRepository sourceRepository;

    @Mock
    private VillageGuard villageGuard;

    @Mock
    private ContentAuditor auditor;

    @InjectMocks
    private VillageHistoryService service;

    private Source source;

    @BeforeEach
    void setUp() {
        source = new Source();
        source.setTitle("Palestinian Encyclopedia");
    }

    // ---------- get ----------

    @Test
    void get_whenVillageDoesNotExist_returns404() {
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
                .when(villageGuard).requireExists(VILLAGE_ID);

        assertStatus(() -> service.get(VILLAGE_ID), HttpStatus.NOT_FOUND);
        verifyNoInteractions(repository);
    }

    @Test
    void get_whenVillageHasNoOverview_returns404() {
        when(repository.findByVillageId(VILLAGE_ID)).thenReturn(Optional.empty());

        assertStatus(() -> service.get(VILLAGE_ID), HttpStatus.NOT_FOUND);
    }

    @Test
    void get_whenOverviewExists_returnsIt() {
        when(repository.findByVillageId(VILLAGE_ID))
                .thenReturn(Optional.of(history("Founded in the Canaanite period.")));

        VillageHistoryResponse response = service.get(VILLAGE_ID);

        assertThat(response.overview()).isEqualTo("Founded in the Canaanite period.");
        assertThat(response.sourceTitle()).isEqualTo("Palestinian Encyclopedia");
    }

    // ---------- upsert ----------

    @Test
    void upsert_whenNoOverviewExists_createsTrimmedOverview() {
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.findByVillageId(VILLAGE_ID)).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(VillageHistory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        VillageHistoryService.UpsertResult result =
                service.upsert(VILLAGE_ID, new VillageHistoryRequest("  Old village overview.  ", SOURCE_ID));

        assertThat(result.created()).isTrue();
        assertThat(result.history().villageId()).isEqualTo(VILLAGE_ID);
        assertThat(result.history().overview()).isEqualTo("Old village overview.");
        assertThat(result.history().verificationStatus()).isEqualTo(VerificationStatus.PENDING);
    }

    @Test
    void upsert_whenOverviewExists_replacesItAndResetsToPending() {
        VillageHistory existing = history("Old text.");
        ReflectionTestUtils.setField(existing, "verificationStatus", VerificationStatus.VERIFIED);

        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.findByVillageId(VILLAGE_ID)).thenReturn(Optional.of(existing));
        when(repository.saveAndFlush(existing)).thenReturn(existing);

        VillageHistoryService.UpsertResult result =
                service.upsert(VILLAGE_ID, new VillageHistoryRequest("New text.", SOURCE_ID));

        assertThat(result.created()).isFalse();
        assertThat(result.history().overview()).isEqualTo("New text.");
        assertThat(result.history().verificationStatus()).isEqualTo(VerificationStatus.PENDING);
    }

    @Test
    void upsert_withUnknownSource_returns400AndDoesNotSave() {
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.empty());

        assertStatus(() -> service.upsert(VILLAGE_ID, new VillageHistoryRequest("Text.", SOURCE_ID)),
                HttpStatus.BAD_REQUEST);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void upsert_whenConcurrentInsertViolatesUniqueVillage_returns409() {
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.findByVillageId(VILLAGE_ID)).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(VillageHistory.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate key"));

        assertStatus(() -> service.upsert(VILLAGE_ID, new VillageHistoryRequest("Text.", SOURCE_ID)),
                HttpStatus.CONFLICT);
    }

    // ---------- delete ----------

    @Test
    void delete_whenOverviewExists_deletesIt() {
        VillageHistory existing = history("Text.");
        when(repository.findByVillageId(VILLAGE_ID)).thenReturn(Optional.of(existing));

        service.delete(VILLAGE_ID);

        verify(repository).delete(existing);
    }

    @Test
    void delete_whenNoOverview_returns404AndDeletesNothing() {
        when(repository.findByVillageId(VILLAGE_ID)).thenReturn(Optional.empty());

        assertStatus(() -> service.delete(VILLAGE_ID), HttpStatus.NOT_FOUND);
        verify(repository, never()).delete(any());
    }

    // ---------- helpers ----------

    private VillageHistory history(String overview) {
        VillageHistory history = new VillageHistory();
        history.setVillageId(VILLAGE_ID);
        history.setOverview(overview);
        history.setSource(source);
        return history;
    }

    private void assertStatus(ThrowingCallable call, HttpStatus expected) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode()).isEqualTo(expected));
    }
}