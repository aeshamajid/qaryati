package com.qaryati.population;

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
import java.time.Year;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for population business rules.
 * Repositories and the village check are mocked, so no database is needed.
 */
@ExtendWith(MockitoExtension.class)
class PopulationRecordServiceTest {

    private static final Long VILLAGE_ID = 1L;
    private static final Long SOURCE_ID = 5L;
    private static final Long RECORD_ID = 10L;

    @Mock
    private PopulationRecordRepository repository;

    @Mock
    private SourceRepository sourceRepository;

    @Mock
    private VillageGuard villageGuard;

    @Mock
    private ContentAuditor auditor;

    @InjectMocks
    private PopulationRecordService service;

    private Source source;

    @BeforeEach
    void setUp() {
        source = new Source();
        source.setTitle("PCBS Census 2017");
    }

    // ---------- getHistory ----------

    @Test
    void getHistory_whenVillageDoesNotExist_returns404AndSkipsQuery() {
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
                .when(villageGuard).requireExists(VILLAGE_ID);

        assertStatus(() -> service.getHistory(VILLAGE_ID), HttpStatus.NOT_FOUND);
        verifyNoInteractions(repository);
    }

    @Test
    void getHistory_returnsRecordsOrderedByYear() {
        when(repository.findByVillageIdOrderByReferenceYearAsc(VILLAGE_ID))
                .thenReturn(List.of(record(1997, 2100), record(2017, 3500)));

        List<PopulationRecordResponse> history = service.getHistory(VILLAGE_ID);

        assertThat(history)
                .extracting(PopulationRecordResponse::referenceYear)
                .containsExactly(1997, 2017);
    }

    // ---------- create ----------

    @Test
    void create_withValidRequest_savesRecordAsPending() {
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.saveAndFlush(any(PopulationRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PopulationRecordResponse response = service.create(VILLAGE_ID, validRequest());

        assertThat(response.villageId()).isEqualTo(VILLAGE_ID);
        assertThat(response.populationCount()).isEqualTo(3500);
        assertThat(response.sourceTitle()).isEqualTo("PCBS Census 2017");
        assertThat(response.verificationStatus()).isEqualTo(VerificationStatus.PENDING);
    }

    @Test
    void create_withFutureYear_returns400AndDoesNotSave() {
        int nextYear = Year.now().getValue() + 1;
        PopulationRecordRequest request =
                new PopulationRecordRequest(nextYear, 3500, RecordType.ESTIMATE, SOURCE_ID);

        assertStatus(() -> service.create(VILLAGE_ID, request), HttpStatus.BAD_REQUEST);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void create_withUnknownSource_returns400AndDoesNotSave() {
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.empty());

        assertStatus(() -> service.create(VILLAGE_ID, validRequest()), HttpStatus.BAD_REQUEST);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void create_withDuplicateRecord_returns409AndDoesNotSave() {
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.existsByVillageIdAndReferenceYearAndRecordTypeAndSourceId(
                VILLAGE_ID, 2017, RecordType.CENSUS, SOURCE_ID)).thenReturn(true);

        assertStatus(() -> service.create(VILLAGE_ID, validRequest()), HttpStatus.CONFLICT);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void create_whenDatabaseRejectsConcurrentDuplicate_returns409() {
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.saveAndFlush(any(PopulationRecord.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate key"));

        assertStatus(() -> service.create(VILLAGE_ID, validRequest()), HttpStatus.CONFLICT);
    }

    // ---------- update ----------

    @Test
    void update_resetsVerifiedRecordToPending() {
        PopulationRecord existing = record(2017, 3000);
        ReflectionTestUtils.setField(existing, "verificationStatus", VerificationStatus.VERIFIED);

        when(repository.findByIdAndVillageId(RECORD_ID, VILLAGE_ID)).thenReturn(Optional.of(existing));
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.saveAndFlush(existing)).thenReturn(existing);

        PopulationRecordResponse response = service.update(VILLAGE_ID, RECORD_ID, validRequest());

        assertThat(response.populationCount()).isEqualTo(3500);
        assertThat(response.verificationStatus()).isEqualTo(VerificationStatus.PENDING);
    }

    @Test
    void update_whenRecordDoesNotExist_returns404() {
        when(repository.findByIdAndVillageId(RECORD_ID, VILLAGE_ID)).thenReturn(Optional.empty());

        assertStatus(() -> service.update(VILLAGE_ID, RECORD_ID, validRequest()), HttpStatus.NOT_FOUND);
    }

    // ---------- delete ----------

    @Test
    void delete_whenRecordExists_deletesIt() {
        PopulationRecord existing = record(2017, 3500);
        when(repository.findByIdAndVillageId(RECORD_ID, VILLAGE_ID)).thenReturn(Optional.of(existing));

        service.delete(VILLAGE_ID, RECORD_ID);

        verify(repository).delete(existing);
    }

    @Test
    void delete_whenRecordDoesNotExist_returns404AndDeletesNothing() {
        when(repository.findByIdAndVillageId(RECORD_ID, VILLAGE_ID)).thenReturn(Optional.empty());

        assertStatus(() -> service.delete(VILLAGE_ID, RECORD_ID), HttpStatus.NOT_FOUND);
        verify(repository, never()).delete(any());
    }

    // ---------- helpers ----------

    private PopulationRecordRequest validRequest() {
        return new PopulationRecordRequest(2017, 3500, RecordType.CENSUS, SOURCE_ID);
    }

    private PopulationRecord record(int year, int count) {
        PopulationRecord record = new PopulationRecord();
        record.setVillageId(VILLAGE_ID);
        record.setReferenceYear(year);
        record.setPopulationCount(count);
        record.setRecordType(RecordType.CENSUS);
        record.setSource(source);
        return record;
    }

    private void assertStatus(ThrowingCallable call, HttpStatus expected) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode()).isEqualTo(expected));
    }
}