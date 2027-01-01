package com.docmanager.document.service;

import com.docmanager.document.dto.DocumentUpdateRequest;
import com.docmanager.document.entity.Document;
import com.docmanager.document.entity.DocumentStatus;
import com.docmanager.document.entity.Folder;
import com.docmanager.document.entity.Tag;
import com.docmanager.document.exception.InvalidRequestException;
import com.docmanager.document.exception.NotFoundException;
import com.docmanager.document.messaging.MessagePublisher.OutgoingMessage;
import com.docmanager.document.repository.DocumentRepository;
import com.docmanager.document.service.StorageService.FileDiscarded;
import com.docmanager.messaging.IndexMessage;
import com.docmanager.messaging.MessagingTopology;
import com.docmanager.messaging.OcrRequestMessage;
import com.docmanager.messaging.ResultMessage;
import com.docmanager.messaging.SummaryRequestMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    @Mock
    private DocumentRepository documentRepository;

    @Mock
    private FolderService folderService;

    @Mock
    private TagService tagService;

    @Mock
    private StorageService storageService;

    @Mock
    private SearchIndexService searchIndexService;

    @Mock
    private TransactionTemplate transaction;

    @Mock
    private ApplicationEventPublisher events;

    @InjectMocks
    private DocumentService documentService;

    private final UUID id = UUID.randomUUID();
    private Document document;

    @BeforeEach
    void setUp() {
        document = document(id, "test.pdf");
    }

    private static Document document(UUID id, String filename) {
        Document document = new Document(filename, "application/pdf", 1L, null, "key");
        ReflectionTestUtils.setField(document, "id", id);
        return document;
    }

    private static MockMultipartFile file(String contentType, String content) {
        return new MockMultipartFile("file", "test.pdf", contentType, content.getBytes());
    }

    private void found() {
        when(documentRepository.findById(id)).thenReturn(Optional.of(document));
    }

    private void runTransactions() {
        when(transaction.execute(any()))
                .thenAnswer(inv -> inv.<TransactionCallback<?>>getArgument(0).doInTransaction(null));
    }

    @Test
    @DisplayName("upload() speichert Datei und Dokument und merkt den OCR-Auftrag vor")
    void upload_storesFileAndDocumentAndQueuesOcr() throws Exception {
        MockMultipartFile pdf = file("application/pdf", "%PDF-1.4");
        runTransactions();
        when(storageService.store(pdf, "test.pdf")).thenReturn("key");
        when(documentRepository.save(any())).thenReturn(document);

        assertThat(documentService.upload(pdf, null)).isSameAs(document);

        verify(events)
                .publishEvent(new OutgoingMessage(MessagingTopology.OCR_REQUEST_KEY, new OcrRequestMessage(id, "key")));
    }

    @Test
    @DisplayName("loadFile() ohne gespeicherte Datei → NotFoundException")
    void loadFile_withoutObjectKey_isNotFound() {
        Document withoutFile = new Document("alt.pdf", "application/pdf", 1L, null, null);

        assertThatThrownBy(() -> documentService.loadFile(withoutFile)).isInstanceOf(NotFoundException.class);
        verifyNoInteractions(storageService);
    }

    @Test
    @DisplayName("upload() löscht die Datei wieder, wenn das Speichern scheitert")
    void upload_whenSaveFails_removesFile() throws Exception {
        MockMultipartFile pdf = file("application/pdf", "%PDF-1.4");
        runTransactions();
        when(storageService.store(pdf, "test.pdf")).thenReturn("key");
        when(documentRepository.save(any())).thenThrow(new IllegalStateException("DB"));

        assertThatThrownBy(() -> documentService.upload(pdf, null)).hasMessage("DB");

        verify(storageService).delete(new FileDiscarded("key"));
    }

    @Test
    @DisplayName("upload() lehnt leere Dateien, falsche Typen und umbenannte Textdateien ab")
    void upload_rejectsInvalidFiles() {
        assertThatThrownBy(() -> documentService.upload(file("application/pdf", ""), null))
                .hasMessageContaining("Die Datei darf nicht leer sein");
        for (MockMultipartFile invalid : List.of(file("text/plain", "%PDF-1.4"), file("application/pdf", "Text"))) {
            assertThatThrownBy(() -> documentService.upload(invalid, null))
                    .isInstanceOf(InvalidRequestException.class)
                    .hasMessageContaining("Nur PDF-Dateien sind erlaubt");
        }
        verifyNoInteractions(storageService, documentRepository, events);
    }

    @Test
    void findById_unknownId_throwsNotFound() {
        assertThatThrownBy(() -> documentService.findById(id)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("OCR-Erfolg macht das Dokument durchsuchbar, spätere Nachrichten ändern nichts")
    void applyOcrResult_isIdempotent() {
        found();

        documentService.applyOcrResult(ResultMessage.succeeded(id, "Hello"));
        documentService.applyOcrResult(ResultMessage.succeeded(id, "anderer Text"));
        documentService.applyOcrResult(ResultMessage.failed(id, "zu spät"));

        assertThat(document.getStatus()).isEqualTo(DocumentStatus.OCR_DONE);
        assertThat(document.getOcrText()).isEqualTo("Hello");
        verify(events, times(1))
                .publishEvent(
                        new OutgoingMessage(MessagingTopology.INDEX_KEY, IndexMessage.upsert(id, "test.pdf", "Hello")));
        verify(events, times(1))
                .publishEvent(new OutgoingMessage(
                        MessagingTopology.SUMMARY_REQUEST_KEY, new SummaryRequestMessage(id, "Hello")));
    }

    @Test
    void applyOcrResult_failure_marksDocumentFailed() {
        found();

        documentService.applyOcrResult(ResultMessage.failed(id, "kaputt"));

        assertThat(document.getStatus()).isEqualTo(DocumentStatus.FAILED);
        verifyNoInteractions(events);
    }

    @Test
    void applyOcrResult_deletedDocument_isDiscarded() {
        documentService.applyOcrResult(ResultMessage.succeeded(id, "Hello"));

        verifyNoInteractions(events);
    }

    @Test
    @DisplayName("Summary-Erfolg speichert die Zusammenfassung, spätere Nachrichten ändern nichts")
    void applySummaryResult_isIdempotent() {
        found();
        document.finishOcr(true, "Hello");

        documentService.applySummaryResult(ResultMessage.succeeded(id, "Kurz"));
        documentService.applySummaryResult(ResultMessage.succeeded(id, "andere Zusammenfassung"));
        documentService.applySummaryResult(ResultMessage.failed(id, "zu spät"));
        documentService.applyOcrResult(ResultMessage.succeeded(id, "verspäteter Text"));
        documentService.applyOcrResult(ResultMessage.failed(id, "verspätet"));

        assertThat(document.getStatus()).isEqualTo(DocumentStatus.SUMMARY_DONE);
        assertThat(document.getSummary()).isEqualTo("Kurz");
        assertThat(document.getOcrText()).isEqualTo("Hello");
        verifyNoInteractions(events);
    }

    @Test
    void applySummaryResult_failure_keepsOcrText() {
        found();
        document.finishOcr(true, "Hello");

        documentService.applySummaryResult(ResultMessage.failed(id, "Status 503"));

        assertThat(document.getStatus()).isEqualTo(DocumentStatus.SUMMARY_FAILED);
        assertThat(document.getOcrText()).isEqualTo("Hello");
        assertThat(document.getSummary()).isNull();
        assertThat(document.isSearchable()).isTrue();
    }

    @Test
    void applySummaryResult_unknownDocument_isIgnored() {
        assertThatCode(() -> documentService.applySummaryResult(ResultMessage.succeeded(id, "Kurz")))
                .doesNotThrowAnyException();

        verify(documentRepository, never()).save(any());
        verifyNoInteractions(events);
    }

    @Test
    @DisplayName("Umbenennen aktualisiert den Index nur bei durchsuchbaren Dokumenten")
    void update_rename_reindexesOnlySearchableDocuments() {
        found();
        documentService.update(id, new DocumentUpdateRequest("pending.pdf", null, false, null));
        verifyNoInteractions(events);

        document.finishOcr(true, "Hello");
        documentService.update(id, new DocumentUpdateRequest("neu.pdf", null, false, null));

        verify(events)
                .publishEvent(
                        new OutgoingMessage(MessagingTopology.INDEX_KEY, IndexMessage.upsert(id, "neu.pdf", "Hello")));
    }

    @Test
    @DisplayName("Eine gescheiterte Zusammenfassung behält den OCR-Text, das Dokument bleibt durchsuchbar")
    void failSummary_keepsTextAndStaysSearchable() {
        assertThat(document.finishSummary(false, null)).isFalse(); // vor der Texterkennung

        document.finishOcr(true, "Hello");

        assertThat(document.finishSummary(false, null)).isTrue();
        assertThat(document.finishSummary(false, null)).isFalse(); // doppelte Nachricht
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.SUMMARY_FAILED);
        assertThat(document.getOcrText()).isEqualTo("Hello");
        assertThat(document.isSearchable()).isTrue();
    }

    @Test
    void update_assignsAndClearsFolder() {
        found();
        UUID folderId = UUID.randomUUID();
        Folder folder = new Folder("Rechnungen", null);
        when(folderService.findById(folderId)).thenReturn(folder);

        assertThat(documentService
                        .update(id, new DocumentUpdateRequest(null, folderId, false, null))
                        .getFolder())
                .isSameAs(folder);
        assertThat(documentService
                        .update(id, new DocumentUpdateRequest(null, null, true, null))
                        .getFolder())
                .isNull();
    }

    @Test
    @DisplayName("Tags werden ersetzt, ohne Angabe bleiben sie erhalten")
    void update_replacesTagsOnlyWhenGiven() {
        found();
        Set<String> names = Set.of("rechnung", "2026");
        when(tagService.findOrCreate(names)).thenReturn(Set.of(new Tag("rechnung"), new Tag("2026")));

        documentService.update(id, new DocumentUpdateRequest(null, null, false, names));
        documentService.update(id, new DocumentUpdateRequest("neu.pdf", null, false, null));
        assertThat(document.getTags()).extracting(Tag::getName).containsExactly("2026", "rechnung");

        documentService.update(id, new DocumentUpdateRequest(null, null, false, Set.of()));
        assertThat(document.getTags()).isEmpty();
    }

    @Test
    @DisplayName("delete() entfernt das Dokument und merkt Index- und Dateilöschung vor")
    void delete_removesDocumentAndSchedulesCleanup() {
        found();

        documentService.delete(id);

        verify(documentRepository).delete(document);
        verify(events).publishEvent(new OutgoingMessage(MessagingTopology.INDEX_KEY, IndexMessage.delete(id)));
        verify(events).publishEvent(new FileDiscarded("key"));
        verifyNoInteractions(storageService); // erst nach dem Commit
    }

    @Test
    @DisplayName("search() behält die Relevanz-Reihenfolge und überspringt gelöschte Dokumente")
    void search_keepsOrderAndSkipsMissing() {
        UUID second = UUID.randomUUID();
        List<UUID> hits = List.of(id, UUID.randomUUID(), second);
        when(searchIndexService.search("Hello")).thenReturn(hits);
        when(documentRepository.findAllById(hits)).thenReturn(List.of(document(second, "b.pdf"), document));

        assertThat(documentService.search("Hello")).extracting(Document::getId).containsExactly(id, second);
    }
}
