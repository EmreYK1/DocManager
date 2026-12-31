package com.docmanager.document.exception;

/** Service-Schicht: Das gesuchte Dokument, der Ordner oder der Kommentar existiert nicht. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
