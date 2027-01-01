package com.docmanager.document.service;

import com.docmanager.document.exception.NotFoundException;
import com.docmanager.document.exception.StorageException;
import io.awspring.cloud.s3.ObjectMetadata;
import io.awspring.cloud.s3.S3Operations;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;

/** Speichert die PDF-Dateien in MinIO. */
@Slf4j
@Service
@RequiredArgsConstructor
public class StorageService {

    private final S3Operations storage;

    @Value("${app.minio.bucket}")
    private final String bucket;

    /** Diese Datei gehört zu keinem Dokument mehr. */
    public record FileDiscarded(String objectKey) {}

    @PostConstruct
    void createBucket() {
        if (!storage.bucketExists(bucket)) {
            storage.createBucket(bucket);
            log.info("MinIO-Bucket '{}' angelegt", bucket);
        }
    }

    /** Speichert die Datei und liefert den Schlüssel, unter dem sie abgelegt wurde. */
    public String store(MultipartFile file, String filename) {
        String objectKey = UUID.randomUUID() + "-" + filename;
        try (InputStream in = file.getInputStream()) {
            storage.upload(
                    bucket,
                    objectKey,
                    in,
                    ObjectMetadata.builder().contentType(file.getContentType()).build());
        } catch (IOException | RuntimeException e) {
            throw new StorageException("Datei konnte nicht gespeichert werden", e);
        }
        log.info("Datei erfolgreich in MinIO gespeichert: bucket={}, objectKey={}", bucket, objectKey);
        return objectKey;
    }

    /** Der Inhalt wird erst beim Ausliefern gelesen, die Datei liegt also nie ganz im Speicher. */
    public Resource load(String objectKey) {
        try {
            Resource file = storage.download(bucket, objectKey);
            if (file.exists()) {
                return file;
            }
        } catch (RuntimeException e) {
            throw new StorageException("Datei konnte nicht geladen werden", e);
        }
        throw new NotFoundException("Datei nicht gefunden: " + objectKey);
    }

    /** Läuft nach dem Commit: Eine Datei verschwindet nie, solange ihr Dokument noch existiert. */
    @TransactionalEventListener(fallbackExecution = true)
    public void delete(FileDiscarded event) {
        try {
            storage.deleteObject(bucket, event.objectKey());
            log.info("Datei erfolgreich aus MinIO gelöscht: bucket={}, objectKey={}", bucket, event.objectKey());
        } catch (RuntimeException e) {
            log.error("Verwaiste Datei im Storage: {}", event.objectKey(), e);
        }
    }
}
