package com.docmanager.document.exception;

/** Zugriff auf den Suchindex (Elasticsearch) fehlgeschlagen. */
public class SearchException extends RuntimeException {

    public SearchException(String message, Throwable cause) {
        super(message, cause);
    }
}
