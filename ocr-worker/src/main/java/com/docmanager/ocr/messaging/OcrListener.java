package com.docmanager.ocr.messaging;

import com.docmanager.messaging.MessagingTopology;
import com.docmanager.messaging.OcrRequestMessage;
import com.docmanager.messaging.ResultMessage;
import com.docmanager.messaging.ResultPublisher;
import com.docmanager.ocr.service.OcrService;
import io.awspring.cloud.s3.S3Operations;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.FileSystemUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Ein Fehler der Texterkennung (z. B. kaputtes PDF) ist ein Ergebnis und wird als solches gemeldet.
 * Alle anderen Fehler, etwa ein nicht erreichbarer Speicher, werden weitergeworfen und wiederholt.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OcrListener {

    private final S3Operations storage;
    private final OcrService ocrService;
    private final ResultPublisher publisher;

    @Value("${app.minio.bucket}")
    private final String bucket;

    @RabbitListener(queues = MessagingTopology.OCR_REQUEST_QUEUE)
    public void handleOcrMessage(OcrRequestMessage message) throws IOException {
        Path dir = Files.createTempDirectory("ocr-");
        try {
            Path pdf = dir.resolve("input.pdf");
            try (InputStream in = storage.download(bucket, message.objectKey()).getInputStream()) {
                Files.copy(in, pdf);
            }
            log.info("Texterkennung für Dokument {}: {} Bytes", message.documentId(), Files.size(pdf));
            publisher.publish(recognize(message, pdf));
        } finally {
            FileSystemUtils.deleteRecursively(dir);
        }
    }

    private ResultMessage recognize(OcrRequestMessage message, Path pdf) {
        try {
            return ResultMessage.succeeded(message.documentId(), ocrService.extractText(pdf));
        } catch (IOException e) {
            log.error("OCR fehlgeschlagen für Dokument-ID: {}", message.documentId(), e);
            return ResultMessage.failed(message.documentId(), "OCR fehlgeschlagen: " + e.getMessage());
        }
    }
}
