package com.docmanager.messaging;

import java.util.UUID;

/** Worker → document-service: erkannter Text bzw. Zusammenfassung, oder der Grund des Scheiterns. */
public record ResultMessage(UUID documentId, String text, boolean success, String errorMessage) {

    public static ResultMessage succeeded(UUID documentId, String text) {
        return new ResultMessage(documentId, text, true, null);
    }

    public static ResultMessage failed(UUID documentId, String errorMessage) {
        return new ResultMessage(documentId, null, false, errorMessage);
    }
}
