package com.qaryati.event;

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

import java.time.Year;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for historical event rules: optional and BCE years,
 * no future dates, and re-review after edits.
 */
@ExtendWith(MockitoExtension.class)
class HistoricalEventServiceTest {

    private static final Long VILLAGE_ID = 1L;
    private static final Long SOURCE_ID = 5L;
    private static final Long EVENT_ID = 20L;

    @Mock
    private HistoricalEventRepository repository;

    @Mock
    private SourceRepository sourceRepository;

    @Mock
    private VillageGuard villageGuard;

    @Mock
    private ContentAuditor auditor;

    @InjectMocks
    private HistoricalEventService service;

    private Source source;

    @BeforeEach
    void setUp() {
        source = new Source();
        source.setTitle("Village Oral History Archive");
    }

    // ---------- timeline ----------

    @Test
    void getTimeline_whenVillageDoesNotExist_returns404() {
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND))
                .when(villageGuard).requireExists(VILLAGE_ID);

        assertStatus(() -> service.getTimeline(VILLAGE_ID), HttpStatus.NOT_FOUND);
        verifyNoInteractions(repository);
    }

    @Test
    void getTimeline_keepsRepositoryOrderIncludingUndatedEventsLast() {
        when(repository.findTimeline(VILLAGE_ID)).thenReturn(List.of(
                event("Canaanite settlement", -1500),
                event("Ottoman census", 1596),
                event("Old mill built", null)));

        List<HistoricalEventResponse> timeline = service.getTimeline(VILLAGE_ID);

        assertThat(timeline)
                .extracting(HistoricalEventResponse::eventYear)
                .containsExactly(-1500, 1596, null);
    }

    // ---------- create ----------

    @Test
    void create_withValidRequest_savesTrimmedEventAsPending() {
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.save(any(HistoricalEvent.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        HistoricalEventResponse response = service.create(VILLAGE_ID,
                new HistoricalEventRequest("  School opened  ", "  First village school.  ", 1952, SOURCE_ID));

        assertThat(response.title()).isEqualTo("School opened");
        assertThat(response.description()).isEqualTo("First village school.");
        assertThat(response.eventYear()).isEqualTo(1952);
        assertThat(response.verificationStatus()).isEqualTo(VerificationStatus.PENDING);
    }

    @Test
    void create_withoutYear_isAccepted() {
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.save(any(HistoricalEvent.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        HistoricalEventResponse response = service.create(VILLAGE_ID,
                new HistoricalEventRequest("Old mill built", "Date unknown.", null, SOURCE_ID));

        assertThat(response.eventYear()).isNull();
    }

    @Test
    void create_withBceYear_isAccepted() {
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.save(any(HistoricalEvent.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        HistoricalEventResponse response = service.create(VILLAGE_ID,
                new HistoricalEventRequest("Canaanite settlement", "Earliest traces.", -1500, SOURCE_ID));

        assertThat(response.eventYear()).isEqualTo(-1500);
    }

    @Test
    void create_withFutureYear_returns400AndDoesNotSave() {
        int nextYear = Year.now().getValue() + 1;

        assertStatus(() -> service.create(VILLAGE_ID,
                        new HistoricalEventRequest("Future", "Not allowed.", nextYear, SOURCE_ID)),
                HttpStatus.BAD_REQUEST);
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
    void update_resetsVerifiedEventToPending() {
        HistoricalEvent existing = event("Old title", 1950);
        ReflectionTestUtils.setField(existing, "verificationStatus", VerificationStatus.VERIFIED);

        when(repository.findByIdAndVillageId(EVENT_ID, VILLAGE_ID)).thenReturn(Optional.of(existing));
        when(sourceRepository.findById(SOURCE_ID)).thenReturn(Optional.of(source));
        when(repository.save(existing)).thenReturn(existing);

        HistoricalEventResponse response = service.update(VILLAGE_ID, EVENT_ID, validRequest());

        assertThat(response.title()).isEqualTo("School opened");
        assertThat(response.verificationStatus()).isEqualTo(VerificationStatus.PENDING);
    }

    @Test
    void update_whenEventDoesNotExist_returns404() {
        when(repository.findByIdAndVillageId(EVENT_ID, VILLAGE_ID)).thenReturn(Optional.empty());

        assertStatus(() -> service.update(VILLAGE_ID, EVENT_ID, validRequest()), HttpStatus.NOT_FOUND);
    }

    // ---------- delete ----------

    @Test
    void delete_whenEventExists_deletesIt() {
        HistoricalEvent existing = event("School opened", 1952);
        when(repository.findByIdAndVillageId(EVENT_ID, VILLAGE_ID)).thenReturn(Optional.of(existing));

        service.delete(VILLAGE_ID, EVENT_ID);

        verify(repository).delete(existing);
    }

    @Test
    void delete_whenEventDoesNotExist_returns404AndDeletesNothing() {
        when(repository.findByIdAndVillageId(EVENT_ID, VILLAGE_ID)).thenReturn(Optional.empty());

        assertStatus(() -> service.delete(VILLAGE_ID, EVENT_ID), HttpStatus.NOT_FOUND);
        verify(repository, never()).delete(any());
    }

    // ---------- helpers ----------

    private HistoricalEventRequest validRequest() {
        return new HistoricalEventRequest("School opened", "First village school.", 1952, SOURCE_ID);
    }

    private HistoricalEvent event(String title, Integer year) {
        HistoricalEvent event = new HistoricalEvent();
        event.setVillageId(VILLAGE_ID);
        event.setTitle(title);
        event.setDescription("Description of " + title);
        event.setEventYear(year);
        event.setSource(source);
        return event;
    }

    private void assertStatus(ThrowingCallable call, HttpStatus expected) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode()).isEqualTo(expected));
    }
}