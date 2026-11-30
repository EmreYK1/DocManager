package com.docmanager.ocr.service.impl;

import com.docmanager.ocr.exception.StorageException;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.MinioClient;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MinioDocumentStoreTest {

    private final MinioClient minioClient = mock(MinioClient.class);
    private final MinioDocumentStore store = new MinioDocumentStore(minioClient, "documents");

    @Test
    void loadsDocument() throws Exception {
        GetObjectResponse response = mock(GetObjectResponse.class);
        when(minioClient.getObject(any(GetObjectArgs.class))).thenReturn(response);

        InputStream result = store.loadDocument("a.pdf");

        assertThat(result).isSameAs(response);
    }

    @Test
    void wrapsMinioErrorInStorageException() throws Exception {
        when(minioClient.getObject(any(GetObjectArgs.class))).thenThrow(new RuntimeException("weg"));

        assertThatThrownBy(() -> store.loadDocument("a.pdf"))
                .isInstanceOf(StorageException.class)
                .hasMessageContaining("a.pdf");
    }
}
