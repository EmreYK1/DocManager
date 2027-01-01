package com.docmanager.document.service;

import com.docmanager.document.dto.DocumentUpdateRequest;
import com.docmanager.document.entity.Document;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class DocumentService {

    private static final byte[] PDF_SIGNATURE = "%PDF-".getBytes(StandardCharsets.US_ASCII);

    private final DocumentRepository documentRepository;
    private final FolderService folderService;
    private final TagService tagService;
    private final StorageService storageService;
    private final SearchIndexService searchIndexService;
    private final TransactionTemplate transaction;
    private final ApplicationEventPublisher events;

    /** Die Datei wird außerhalb der Transaktion gespeichert, damit keine DB-Verbindung darauf wartet. */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public Document upload(MultipartFile file, UUID folderId) throws IOException {
        requirePdf(file);
        String filename = StringUtils.hasText(file.getOriginalFilename()) ? file.getOriginalFilename() : file.getName();
        String objectKey = storageService.store(file, filename);
        try {
            return transaction.execute(status -> {
                Folder folder = folderId != null ? folderService.findById(folderId) : null;
                Document document = documentRepository.save(
                        new Document(filename, file.getContentType(), file.getSize(), folder, objectKey));
                send(MessagingTopology.OCR_REQUEST_KEY, new OcrRequestMessage(document.getId(), objectKey));
                log.info("Dokument erstellt: id={}, filename={}", document.getId(), filename);
                return document;
            });
        } catch (RuntimeException e) {
            log.warn("Speichern fehlgeschlagen, lösche Datei {} aus dem Storage", objectKey);
            storageService.delete(new FileDiscarded(objectKey));
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public Document findById(UUID id) {
        return documentRepository
                .findById(id)
                .orElseThrow(() -> new NotFoundException("Dokument nicht gefunden: " + id));
    }

    /** Die Originaldatei. Ohne Transaktion, damit keine DB-Verbindung auf MinIO wartet. */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public Resource loadFile(Document document) {
        if (document.getObjectKey() == null) {
            throw new NotFoundException("Zu diesem Dokument ist keine Datei gespeichert: " + document.getId());
        }
        return storageService.load(document.getObjectKey());
    }

    @Transactional(readOnly = true)
    public List<Document> findAll() {
        return documentRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Document> findByTag(String tag) {
        return documentRepository.findByTagsName(Tag.normalize(tag));
    }

    public Document update(UUID id, DocumentUpdateRequest update) {
        Document document = findById(id);
        if (update.clearFolder()) {
            document.setFolder(null);
        } else if (update.folderId() != null) {
            document.setFolder(folderService.findById(update.folderId()));
        }
        if (update.tags() != null) {
            document.replaceTags(tagService.findOrCreate(update.tags()));
        }
        if (update.filename() != null && !update.filename().equals(document.getFilename())) {
            document.setFilename(update.filename());
            if (document.isSearchable()) {
                requestIndexing(document);
            }
        }
        return document;
    }

    /** Idempotent: Doppelte oder verspätete Ergebnisse ändern nichts. Fehler lösen die Wiederholung aus. */
    @RabbitListener(queues = MessagingTopology.OCR_RESULT_QUEUE)
    public void applyOcrResult(ResultMessage result) {
        Document document = documentRepository.findById(result.documentId()).orElse(null);
        if (document == null || !document.finishOcr(result.success(), result.text())) {
            log.warn("OCR-Ergebnis verworfen (Dokument gelöscht oder schon fertig): {}", result.documentId());
            return;
        }
        logResult("Texterkennung", result);
        if (result.success()) {
            requestIndexing(document);
            send(MessagingTopology.SUMMARY_REQUEST_KEY, new SummaryRequestMessage(document.getId(), result.text()));
        }
    }

    /** Idempotent wie {@link #applyOcrResult}. */
    @RabbitListener(queues = MessagingTopology.SUMMARY_RESULT_QUEUE)
    public void applySummaryResult(ResultMessage result) {
        Document document = documentRepository.findById(result.documentId()).orElse(null);
        if (document == null || !document.finishSummary(result.success(), result.text())) {
            log.warn("Summary-Ergebnis verworfen (Dokument gelöscht oder schon fertig): {}", result.documentId());
            return;
        }
        logResult("Zusammenfassung", result);
    }

    public void delete(UUID id) {
        Document document = findById(id);
        documentRepository.delete(document);
        send(MessagingTopology.INDEX_KEY, IndexMessage.delete(id));
        if (document.getObjectKey() != null) {
            events.publishEvent(new FileDiscarded(document.getObjectKey()));
        }
        log.info("Dokument gelöscht: id={}", id);
    }

    /** Sucht Dokumente per Elasticsearch, nach Relevanz sortiert. */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public List<Document> search(String query) {
        List<UUID> ids = searchIndexService.search(query);
        Map<UUID, Document> byId = documentRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Document::getId, Function.identity()));
        // Reihenfolge der Relevanz beibehalten, IDs ohne Dokument in der DB überspringen
        return ids.stream().map(byId::get).filter(Objects::nonNull).toList();
    }

    private void requestIndexing(Document document) {
        send(
                MessagingTopology.INDEX_KEY,
                IndexMessage.upsert(document.getId(), document.getFilename(), document.getOcrText()));
    }

    /** Gesendet wird erst nach dem Commit, siehe MessagePublisher. */
    private void send(String routingKey, Object payload) {
        events.publishEvent(new OutgoingMessage(routingKey, payload));
    }

    private static void logResult(String step, ResultMessage result) {
        if (result.success()) {
            log.info("{} abgeschlossen: id={}", step, result.documentId());
        } else {
            log.warn("{} fehlgeschlagen: id={}, grund={}", step, result.documentId(), result.errorMessage());
        }
    }

    private static void requirePdf(MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new InvalidRequestException("Die Datei darf nicht leer sein");
        }
        // Den Content-Type bestimmt der Client, deshalb zählt zusätzlich der Dateianfang
        try (InputStream in = file.getInputStream()) {
            if (!"application/pdf".equalsIgnoreCase(file.getContentType())
                    || !Arrays.equals(in.readNBytes(PDF_SIGNATURE.length), PDF_SIGNATURE)) {
                throw new InvalidRequestException("Nur PDF-Dateien sind erlaubt");
            }
        }
    }
}
