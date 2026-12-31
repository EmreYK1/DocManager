package com.docmanager.document.exception;

/** Fachliche Regel verletzt, z. B. eine Datei, die kein PDF ist. */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
