package com.docmanager.batch.exception;

/** Der Inhalt einer Zugriffslog-Datei ist fehlerhaft. Ein erneuter Versuch würde daran nichts ändern. */
public class InvalidAccessLogException extends RuntimeException {

    public InvalidAccessLogException(String message, Throwable cause) {
        super(message, cause);
    }
}
