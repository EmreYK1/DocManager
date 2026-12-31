package com.docmanager.ocr.messaging;

import com.docmanager.messaging.OcrRequestMessage;
import com.docmanager.messaging.ResultMessage;
import com.docmanager.messaging.ResultPublisher;
import com.docmanager.ocr.service.OcrException;
import com.docmanager.ocr.service.OcrService;
import io.awspring.cloud.s3.S3Operations;
import io.awspring.cloud.s3.S3Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OcrListenerTest {

    @Mock
    private S3Operations storage;

    @Mock
    private S3Resource file;

    @Mock
    private OcrService ocrService;

    @Mock
    private ResultPublisher publisher;

    private OcrListener listener;
    private final UUID id = UUID.randomUUID();
    private final OcrRequestMessage request = new OcrRequestMessage(id, "key");

    @BeforeEach
    void setUp() {
        listener = new OcrListener(storage, ocrService, publisher, "documents");
        when(storage.download("documents", "key")).thenReturn(file);
    }

    @Test
    @DisplayName("Erfolg wird gemeldet und das temporäre Verzeichnis gelöscht")
    void success_publishesText_andDeletesTempFiles() throws Exception {
        when(file.getInputStream()).thenReturn(new ByteArrayInputStream("%PDF-".getBytes()));
        AtomicReference<Path> pdf = new AtomicReference<>();
        when(ocrService.extractText(any())).thenAnswer(inv -> {
            pdf.set(inv.getArgument(0));
            assertThat(pdf.get()).hasContent("%PDF-");
            return "Hello";
        });

        listener.handleOcrMessage(request);

        verify(publisher).publish(ResultMessage.succeeded(id, "Hello"));
        assertThat(pdf.get().getParent()).doesNotExist();
    }

    @Test
    @DisplayName("Ein OCR-Fehler ist ein Ergebnis und wird nicht wiederholt")
    void ocrError_publishesFailure() throws Exception {
        when(file.getInputStream()).thenReturn(new ByteArrayInputStream("%PDF-".getBytes()));
        when(ocrService.extractText(any())).thenThrow(new OcrException("kaputt"));

        listener.handleOcrMessage(request);

        verify(publisher).publish(ResultMessage.failed(id, "OCR fehlgeschlagen: kaputt"));
    }

    @Test
    @DisplayName("Speicherfehler werden weitergeworfen, damit der Auftrag wiederholt wird")
    void storageError_isRethrown() throws Exception {
        when(file.getInputStream()).thenThrow(new IOException("MinIO weg"));

        assertThatThrownBy(() -> listener.handleOcrMessage(request)).hasMessage("MinIO weg");
        verifyNoInteractions(ocrService, publisher);
    }
}
