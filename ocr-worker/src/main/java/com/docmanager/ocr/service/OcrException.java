package com.docmanager.ocr.service;

import java.io.IOException;

public class OcrException extends IOException {
    public OcrException(String message) {
        super(message);
    }
}
