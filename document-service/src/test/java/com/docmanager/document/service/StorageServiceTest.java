package com.docmanager.document.service;

import com.docmanager.document.exception.NotFoundException;
import com.docmanager.document.exception.StorageException;
import com.docmanager.document.service.StorageService.FileDiscarded;
import io.awspring.cloud.s3.ObjectMetadata;
import io.awspring.cloud.s3.S3Operations;
import io.awspring.cloud.s3.S3Resource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class StorageServiceTest {

    private final S3Operations storage = mock(S3Operations.class);
    private final StorageService service = new StorageService(storage, "bucket");
    private final MockMultipartFile file =
            new MockMultipartFile("file", "sample.pdf", "application/pdf", "test".getBytes());

    @Test
    @DisplayName("store() lädt die Datei hoch und liefert den Schlüssel")
    void store_returnsObjectKey() throws Exception {
        String objectKey = service.store(file, "sample.pdf");

        assertThat(objectKey).endsWith("-sample.pdf");
        ArgumentCaptor<ObjectMetadata> metadata = ArgumentCaptor.forClass(ObjectMetadata.class);
        verify(storage).upload(eq("bucket"), eq(objectKey), any(), metadata.capture());
        assertThat(metadata.getValue().getContentType()).isEqualTo("application/pdf");
    }

    @Test
    void store_failure_isThrown() {
        when(storage.upload(any(), any(), any(), any())).thenThrow(new IllegalStateException("MinIO weg"));

        assertThatThrownBy(() -> service.store(file, "sample.pdf"))
                .isInstanceOf(StorageException.class)
                .hasRootCauseMessage("MinIO weg");
    }

    @Test
    void load_returnsFile_orNotFound() {
        S3Resource resource = mock(S3Resource.class);
        when(storage.download("bucket", "key")).thenReturn(resource);
        when(resource.exists()).thenReturn(true, false);

        assertThat(service.load("key")).isSameAs(resource);
        assertThatThrownBy(() -> service.load("key")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void load_failure_isThrown() {
        when(storage.download("bucket", "key")).thenThrow(new IllegalStateException("MinIO weg"));

        assertThatThrownBy(() -> service.load("key")).isInstanceOf(StorageException.class);
    }

    @Test
    @DisplayName("Ein Fehler beim Löschen wird nur geloggt")
    void delete_failure_isOnlyLogged() {
        doThrow(new IllegalStateException("MinIO weg")).when(storage).deleteObject("bucket", "key");

        assertThatCode(() -> service.delete(new FileDiscarded("key"))).doesNotThrowAnyException();
        verify(storage).deleteObject("bucket", "key");
    }

    @Test
    void createsBucketOnlyWhenMissing() {
        service.createBucket();
        verify(storage).createBucket("bucket");

        when(storage.bucketExists("bucket")).thenReturn(true);
        service.createBucket();
        verify(storage, times(1)).createBucket("bucket");
    }
}
