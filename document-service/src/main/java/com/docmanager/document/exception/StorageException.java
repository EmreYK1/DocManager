package com.docmanager.document.exception;

/** Zugriff auf den Dateispeicher (MinIO) fehlgeschlagen. */
public class StorageException extends RuntimeException {

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
